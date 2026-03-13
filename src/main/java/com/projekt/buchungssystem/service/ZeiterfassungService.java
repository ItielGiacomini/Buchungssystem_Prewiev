package com.projekt.buchungssystem.service;

import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.model.Zeiterfassung;
import com.projekt.buchungssystem.repository.ZeiterfassungRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ZeiterfassungService {

    private final ZeiterfassungRepository zeiterfassungRepository;

    public ZeiterfassungService(ZeiterfassungRepository zeiterfassungRepository) {
        this.zeiterfassungRepository = zeiterfassungRepository;
    }

    public Optional<Zeiterfassung> findOffenerEintrag(Mitarbeiter mitarbeiter) {
        return zeiterfassungRepository.findByMitarbeiterAndEndUhrzeitIsNull(mitarbeiter);
    }

    @Transactional
    public Zeiterfassung einstempeln(Mitarbeiter mitarbeiter) {
        if (findOffenerEintrag(mitarbeiter).isPresent()) {
            throw new IllegalStateException("Bereits eingestempelt.");
        }
        Zeiterfassung z = new Zeiterfassung();
        z.setMitarbeiter(mitarbeiter);
        z.setDatum(LocalDate.now());
        z.setStartUhrzeit(LocalTime.now().withSecond(0).withNano(0));
        return zeiterfassungRepository.save(z);
    }

    @Transactional
    public Zeiterfassung ausstempeln(Mitarbeiter mitarbeiter) {
        Zeiterfassung z = findOffenerEintrag(mitarbeiter)
            .orElseThrow(() -> new IllegalStateException("Kein offener Eintrag vorhanden."));
        z.setEndUhrzeit(LocalTime.now().withSecond(0).withNano(0));
        return zeiterfassungRepository.save(z);
    }

    @Transactional
    public Zeiterfassung manuellHinzufuegen(Mitarbeiter mitarbeiter, LocalDate datum,
            LocalTime startUhrzeit, LocalTime endUhrzeit, Integer pauseMinuten, String notiz) {
        if (endUhrzeit != null && endUhrzeit.isBefore(startUhrzeit)) {
            throw new IllegalArgumentException("Endzeit darf nicht vor Startzeit liegen.");
        }
        Zeiterfassung z = new Zeiterfassung();
        z.setMitarbeiter(mitarbeiter);
        z.setDatum(datum);
        z.setStartUhrzeit(startUhrzeit);
        z.setEndUhrzeit(endUhrzeit);
        z.setPauseMinuten(pauseMinuten != null ? pauseMinuten : 0);
        z.setNotiz(notiz);
        z.setManuellBearbeitet(true);
        return zeiterfassungRepository.save(z);
    }

    public List<Zeiterfassung> findLetzten30Tage(Mitarbeiter mitarbeiter) {
        return findZeitraum(mitarbeiter, LocalDate.now().minusDays(30), LocalDate.now());
    }

    public List<Zeiterfassung> findZeitraum(Mitarbeiter mitarbeiter, LocalDate von, LocalDate bis) {
        return zeiterfassungRepository
            .findByMitarbeiterAndDatumBetweenOrderByDatumDescStartUhrzeitDesc(mitarbeiter, von, bis);
    }

    public List<Zeiterfassung> findAlle(Mitarbeiter mitarbeiter) {
        return zeiterfassungRepository.findByMitarbeiterOrderByDatumDescStartUhrzeitDesc(mitarbeiter);
    }

    /** Einträge eines Jahres — für Admin-Views (begrenzt unbounded findAlle). */
    public List<Zeiterfassung> findJahr(Mitarbeiter mitarbeiter, int jahr) {
        LocalDate von = LocalDate.of(jahr, 1, 1);
        LocalDate bis = LocalDate.of(jahr, 12, 31);
        return findZeitraum(mitarbeiter, von, bis);
    }

    /** Netto-Minuten aus einer bereits geladenen Liste (kein extra DB-Trip). */
    public long nettoMinuten(List<Zeiterfassung> eintraege) {
        return eintraege.stream()
            .filter(e -> e.getEndUhrzeit() != null)
            .mapToLong(e -> Math.max(0,
                java.time.Duration.between(e.getStartUhrzeit(), e.getEndUhrzeit()).toMinutes()
                - (e.getPauseMinuten() != null ? e.getPauseMinuten() : 0)))
            .sum();
    }

    /** Netto-Minuten in einem Zeitraum — lädt Daten aus DB. Nur verwenden wenn noch keine Liste vorliegt. */
    public long nettoMinutenZeitraum(Mitarbeiter mitarbeiter, LocalDate von, LocalDate bis) {
        return nettoMinuten(findZeitraum(mitarbeiter, von, bis));
    }

    /** Korrigiert die Startzeit eines noch offenen Eintrags. */
    @Transactional
    public void startzeitKorrigieren(Long eintragsId, LocalTime neueStartzeit) {
        Zeiterfassung z = zeiterfassungRepository.findById(eintragsId)
            .orElseThrow(() -> new IllegalArgumentException("Eintrag nicht gefunden"));
        if (z.getEndUhrzeit() != null) {
            throw new IllegalStateException("Nur offene Einträge können korrigiert werden.");
        }
        z.setStartUhrzeit(neueStartzeit);
        z.setManuellBearbeitet(true);
        zeiterfassungRepository.save(z);
    }

    /** Aktualisiert einen abgeschlossenen Eintrag (Admin). */
    @Transactional
    public Zeiterfassung aktualisieren(Long id, LocalDate datum, LocalTime start,
                                       LocalTime end, Integer pause, String notiz) {
        Zeiterfassung z = zeiterfassungRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Eintrag nicht gefunden"));
        if (end != null && end.isBefore(start)) {
            throw new IllegalArgumentException("Endzeit darf nicht vor Startzeit liegen.");
        }
        z.setDatum(datum);
        z.setStartUhrzeit(start);
        z.setEndUhrzeit(end);
        z.setPauseMinuten(pause != null ? pause : 0);
        z.setNotiz(notiz);
        z.setManuellBearbeitet(true);
        return zeiterfassungRepository.save(z);
    }

    public java.util.Optional<com.projekt.buchungssystem.model.Zeiterfassung> findById(Long id) {
        return zeiterfassungRepository.findById(id);
    }

    /** Löscht einen Eintrag (Admin). */
    @Transactional
    public void loeschen(Long id) {
        zeiterfassungRepository.deleteById(id);
    }
}
