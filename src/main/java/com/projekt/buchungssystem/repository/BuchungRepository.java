package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Buchung.BuchungStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface BuchungRepository extends JpaRepository<Buchung, Long> {

    // Alle Buchungen eines Kunden (ohne JOIN FETCH — nur intern, wenn Relationen nicht gebraucht)
    List<Buchung> findByBenutzerId(Long benutzerId);

    // Buchungen eines Kunden inkl. Mitarbeiter + Dienstleistung (kein N+1 im Dashboard)
    @Query("""
        SELECT b FROM Buchung b
        JOIN FETCH b.mitarbeiter
        JOIN FETCH b.dienstleistung
        WHERE b.benutzer.id = :benutzerId
        ORDER BY b.datum DESC, b.startUhrzeit DESC
    """)
    List<Buchung> findByBenutzerIdMitDetails(@Param("benutzerId") Long benutzerId);

    // Alle Buchungen eines Mitarbeiters
    List<Buchung> findByMitarbeiterId(Integer mitarbeiterId);

    // Buchungen nach Status
    List<Buchung> findByStatus(BuchungStatus status);

    // Buchungen eines Mitarbeiters an einem bestimmten Datum
    List<Buchung> findByMitarbeiterIdAndDatum(Integer mitarbeiterId, LocalDate datum);

    // Buchungen eines Mitarbeiters mit JOIN FETCH (kein N+1)
    @Query("""
        SELECT b FROM Buchung b
        JOIN FETCH b.benutzer
        JOIN FETCH b.dienstleistung
        WHERE b.mitarbeiter.id = :mitarbeiterId
        ORDER BY b.datum DESC, b.startUhrzeit DESC
    """)
    List<Buchung> findByMitarbeiterIdMitDetails(@Param("mitarbeiterId") Integer mitarbeiterId);

    @Query("""
        SELECT b FROM Buchung b
        JOIN FETCH b.benutzer
        JOIN FETCH b.dienstleistung
        WHERE b.mitarbeiter.id = :mitarbeiterId AND b.datum = :datum
        ORDER BY b.startUhrzeit ASC
    """)
    List<Buchung> findByMitarbeiterIdAndDatumMitDetails(
        @Param("mitarbeiterId") Integer mitarbeiterId,
        @Param("datum") LocalDate datum);

    @Query("""
        SELECT b FROM Buchung b
        JOIN FETCH b.benutzer
        JOIN FETCH b.dienstleistung
        WHERE b.mitarbeiter.id = :mitarbeiterId AND b.datum >= :ab
        ORDER BY b.datum ASC, b.startUhrzeit ASC
    """)
    List<Buchung> findByMitarbeiterIdAndDatumAbMitDetails(
        @Param("mitarbeiterId") Integer mitarbeiterId,
        @Param("ab") LocalDate ab);

    @Query("""
        SELECT b FROM Buchung b
        JOIN FETCH b.benutzer
        JOIN FETCH b.dienstleistung
        WHERE b.mitarbeiter.id = :mitarbeiterId AND b.datum < :bis
        ORDER BY b.datum DESC, b.startUhrzeit DESC
    """)
    List<Buchung> findByMitarbeiterIdAndDatumVorMitDetails(
        @Param("mitarbeiterId") Integer mitarbeiterId,
        @Param("bis") LocalDate bis);

    // Alle Buchungen mit Benutzer, Mitarbeiter und Dienstleistung in einer Query (kein N+1)
    @Query("""
        SELECT DISTINCT b FROM Buchung b
        JOIN FETCH b.benutzer
        JOIN FETCH b.mitarbeiter
        JOIN FETCH b.dienstleistung
        ORDER BY b.datum DESC, b.startUhrzeit DESC
    """)
    List<Buchung> findAllMitDetails();

    // Admin-Dashboard: nur Buchungen ab einem Datum (begrenzt unbounded Load)
    @Query("""
        SELECT DISTINCT b FROM Buchung b
        JOIN FETCH b.benutzer
        JOIN FETCH b.mitarbeiter
        JOIN FETCH b.dienstleistung
        WHERE b.datum >= :ab
        ORDER BY b.datum DESC, b.startUhrzeit DESC
    """)
    List<Buchung> findAllMitDetailsAb(@Param("ab") LocalDate ab);

    // COUNT-Queries für Statistiken (kein Full-Table-Scan + Java-Filter)
    long countByStatus(BuchungStatus status);

    // Alle aktiven Buchungen mehrerer Mitarbeiter für einen Monat (Kalender-API)
    @Query("""
        SELECT b FROM Buchung b
        WHERE b.mitarbeiter.id IN :mitarbeiterIds
        AND b.datum BETWEEN :von AND :bis
        AND b.status != 'STORNIERT'
    """)
    List<Buchung> findByMitarbeiterIdsAndDatumBetween(
        @Param("mitarbeiterIds") List<Integer> mitarbeiterIds,
        @Param("von") LocalDate von,
        @Param("bis") LocalDate bis);

    // Alle aktiven Buchungen mehrerer Mitarbeiter für einen Tag (Zeitslot-API)
    @Query("""
        SELECT b FROM Buchung b
        WHERE b.mitarbeiter.id IN :mitarbeiterIds
        AND b.datum = :datum
        AND b.status != 'STORNIERT'
    """)
    List<Buchung> findByMitarbeiterIdsAndDatum(
        @Param("mitarbeiterIds") List<Integer> mitarbeiterIds,
        @Param("datum") LocalDate datum);

    // Admin-Dashboard: paginiert + gefiltert (Status + Suche), kein N+1
    @EntityGraph(attributePaths = {"benutzer", "mitarbeiter", "dienstleistung"})
    @Query("""
        SELECT b FROM Buchung b
        WHERE (:ab IS NULL OR b.datum >= :ab)
        AND (:status IS NULL OR b.status = :status)
        AND (:suche IS NULL
            OR LOWER(CONCAT(b.benutzer.vorname, ' ', b.benutzer.nachname)) LIKE LOWER(CONCAT('%', :suche, '%'))
            OR LOWER(b.benutzer.email) LIKE LOWER(CONCAT('%', :suche, '%'))
            OR LOWER(b.dienstleistung.name) LIKE LOWER(CONCAT('%', :suche, '%'))
            OR LOWER(CONCAT(b.mitarbeiter.vorname, ' ', b.mitarbeiter.nachname)) LIKE LOWER(CONCAT('%', :suche, '%')))
        ORDER BY b.datum DESC, b.startUhrzeit DESC
    """)
    Page<Buchung> findAllFiltered(
        @Param("ab") LocalDate ab,
        @Param("status") BuchungStatus status,
        @Param("suche") String suche,
        Pageable pageable);

    // Prüfen ob ein Zeitslot bereits belegt ist
    @Query("""
        SELECT COUNT(b) > 0 FROM Buchung b
        WHERE b.mitarbeiter.id = :mitarbeiterId
        AND b.datum = :datum
        AND b.status != 'STORNIERT'
        AND (b.startUhrzeit < :endUhrzeit AND b.endUhrzeit > :startUhrzeit)
    """)
    boolean isZeitslotBelegt(
        @Param("mitarbeiterId") Integer mitarbeiterId,
        @Param("datum") LocalDate datum,
        @Param("startUhrzeit") java.time.LocalTime startUhrzeit,
        @Param("endUhrzeit") java.time.LocalTime endUhrzeit
    );
}
