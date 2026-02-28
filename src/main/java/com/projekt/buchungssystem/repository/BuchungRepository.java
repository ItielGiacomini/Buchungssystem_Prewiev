package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Buchung.BuchungStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface BuchungRepository extends JpaRepository<Buchung, Long> {

    // Alle Buchungen eines Kunden
    List<Buchung> findByBenutzerId(Long benutzerId);

    // Alle Buchungen eines Mitarbeiters
    List<Buchung> findByMitarbeiterId(Integer mitarbeiterId);

    // Buchungen nach Status
    List<Buchung> findByStatus(BuchungStatus status);

    // Buchungen eines Mitarbeiters an einem bestimmten Datum
    List<Buchung> findByMitarbeiterIdAndDatum(Integer mitarbeiterId, LocalDate datum);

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
