package com.projekt.buchungssystem.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Buchung.BuchungStatus;
import com.projekt.buchungssystem.model.BuchungLog;
import com.projekt.buchungssystem.model.Dienstleistung;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.repository.BenutzerRepository;
import com.projekt.buchungssystem.repository.BuchungLogRepository;
import com.projekt.buchungssystem.repository.BuchungRepository;
import com.projekt.buchungssystem.repository.DienstleistungRepository;
import com.projekt.buchungssystem.repository.MitarbeiterRepository;

@Service
@Transactional(readOnly = true)
public class BuchungService {

    @Value("${app.admin.email:admin@buchung.de}")
    private String adminEmail;

    private final BuchungRepository buchungRepository;
    private final BuchungLogRepository buchungLogRepository;
    private final BenutzerRepository benutzerRepository;
    private final MitarbeiterRepository mitarbeiterRepository;
    private final DienstleistungRepository dienstleistungRepository;
    private final EmailService emailService;

    public BuchungService(BuchungRepository buchungRepository,
                          BuchungLogRepository buchungLogRepository,
                          BenutzerRepository benutzerRepository,
                          MitarbeiterRepository mitarbeiterRepository,
                          DienstleistungRepository dienstleistungRepository,
                          EmailService emailService) {
        this.buchungRepository = buchungRepository;
        this.buchungLogRepository = buchungLogRepository;
        this.benutzerRepository = benutzerRepository;
        this.mitarbeiterRepository = mitarbeiterRepository;
        this.dienstleistungRepository = dienstleistungRepository;
        this.emailService = emailService;
    }

    public List<Buchung> alleMitDetails() {
        return buchungRepository.findAllMitDetails();
    }

    public List<Buchung> alleMitDetailsAb(LocalDate ab) {
        return buchungRepository.findAllMitDetailsAb(ab);
    }

    public Page<Buchung> alleMitDetailsFiltered(LocalDate ab, BuchungStatus status, String suche, Pageable pageable) {
        String sucheParam = (suche != null && !suche.isBlank()) ? suche.strip() : null;
        return buchungRepository.findAllFiltered(ab, status, sucheParam, pageable);
    }

    public long countGesamt() {
        return buchungRepository.count();
    }

    public long countByStatus(BuchungStatus status) {
        return buchungRepository.countByStatus(status);
    }

    public List<Buchung> findByBenutzer(Long benutzerId) {
        return buchungRepository.findByBenutzerId(benutzerId);
    }

    public List<Buchung> findByBenutzerMitDetails(Long benutzerId) {
        return buchungRepository.findByBenutzerIdMitDetails(benutzerId);
    }

    public List<Buchung> findByMitarbeiter(Integer mitarbeiterId) {
        return buchungRepository.findByMitarbeiterId(mitarbeiterId);
    }

    public List<Buchung> findByMitarbeiterHeute(Integer mitarbeiterId) {
        return buchungRepository.findByMitarbeiterIdAndDatumMitDetails(mitarbeiterId, LocalDate.now());
    }

    public List<Buchung> findByMitarbeiterAmDatum(Integer mitarbeiterId, LocalDate datum) {
        return buchungRepository.findByMitarbeiterIdAndDatumMitDetails(mitarbeiterId, datum);
    }

    public List<Buchung> findByMitarbeiterKommend(Integer mitarbeiterId) {
        return buchungRepository.findByMitarbeiterIdAndDatumAbMitDetails(mitarbeiterId, LocalDate.now());
    }

    public List<Buchung> findByMitarbeiterVergangen(Integer mitarbeiterId) {
        return buchungRepository.findByMitarbeiterIdAndDatumVorMitDetails(mitarbeiterId, LocalDate.now());
    }

    public List<Buchung> findByMitarbeiterMitDetails(Integer mitarbeiterId) {
        return buchungRepository.findByMitarbeiterIdMitDetails(mitarbeiterId);
    }

    public Optional<Buchung> findById(Long id) {
        return buchungRepository.findById(id);
    }

    @Transactional
    public Buchung erstellen(Long benutzerId, Integer mitarbeiterId,
                             Integer dienstleistungId, LocalDate datum,
                             LocalTime startUhrzeit, String notizen) {

        Benutzer benutzer = benutzerRepository.findById(benutzerId)
            .orElseThrow(() -> new IllegalArgumentException("Benutzer nicht gefunden"));

        Mitarbeiter mitarbeiter = mitarbeiterRepository.findById(mitarbeiterId)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));

        Dienstleistung dienstleistung = dienstleistungRepository.findById(dienstleistungId)
            .orElseThrow(() -> new IllegalArgumentException("Dienstleistung nicht gefunden"));

        LocalTime endUhrzeit = startUhrzeit.plusMinutes(dienstleistung.getDauerMinuten());

        if (buchungRepository.isZeitslotBelegt(mitarbeiterId, datum, startUhrzeit, endUhrzeit)) {
            throw new IllegalStateException("Dieser Zeitslot ist bereits belegt.");
        }

        Buchung buchung = new Buchung();
        buchung.setBenutzer(benutzer);
        buchung.setMitarbeiter(mitarbeiter);
        buchung.setDienstleistung(dienstleistung);
        buchung.setDatum(datum);
        buchung.setStartUhrzeit(startUhrzeit);
        buchung.setEndUhrzeit(endUhrzeit);
        buchung.setNotizen(notizen);
        buchung.setStatus(BuchungStatus.AUSSTEHEND);
        
        Buchung gespeichert;
        try {
            gespeichert = buchungRepository.save(buchung);
        } catch (DataIntegrityViolationException e) {
            // Tritt auf, wenn zwei Nutzer denselben Slot gleichzeitig gebucht haben
            throw new IllegalStateException("Dieser Zeitslot wurde soeben von jemand anderem gebucht. Bitte wähle einen anderen Termin.");
        }
        logStatusAenderung(gespeichert, null, BuchungStatus.AUSSTEHEND, benutzerId, "Buchung erstellt");

        // Bestätigungsmail senden
        emailService.buchungsbestaetigung(gespeichert);
        
        // Benachrichtigung an Admin (asynchron via @Async in EmailService)
        emailService.neubuchungAnAdmin(gespeichert, adminEmail);

        // Benachrichtigung an Mitarbeiter (asynchron)
        emailService.neueBuchungAnMitarbeiter(gespeichert);

        return gespeichert;
    }

    @Transactional
    public Buchung statusAendern(Long buchungId, BuchungStatus neuerStatus,
                                  Long geaendertVon, String kommentar) {
        Buchung buchung = buchungRepository.findById(buchungId)
            .orElseThrow(() -> new IllegalArgumentException("Buchung nicht gefunden"));

        BuchungStatus alterStatus = buchung.getStatus();
        buchung.setStatus(neuerStatus);
        Buchung gespeichert = buchungRepository.save(buchung);

        logStatusAenderung(gespeichert, alterStatus, neuerStatus, geaendertVon, kommentar);

        // Kunden informieren wenn Status sich ändert
        if (neuerStatus == BuchungStatus.BESTAETIGT) {
            emailService.buchungBestaetigt(gespeichert);
        } else if (neuerStatus == BuchungStatus.STORNIERT) {
            emailService.buchungStorniert(gespeichert);
        }
        return gespeichert;
    }
    
    @Transactional
    public Buchung stornieren(Long buchungId, Long geaendertVon) {
        // statusAendern() sendet die Stornierungsmail bereits intern
        return statusAendern(buchungId, BuchungStatus.STORNIERT, geaendertVon, "Buchung storniert");
    }

    private void logStatusAenderung(Buchung buchung, BuchungStatus alterStatus,
                                     BuchungStatus neuerStatus, Long geaendertVon,
                                     String kommentar) {
        BuchungLog log = new BuchungLog();
        log.setBuchung(buchung);
        log.setAlterStatus(alterStatus != null ? alterStatus.name() : null);
        log.setNeuerStatus(neuerStatus.name());
        log.setGeaendertVon(geaendertVon);
        log.setKommentar(kommentar);
        buchungLogRepository.save(log);
    }

    public List<BuchungLog> findLogsByBuchung(Long buchungId) {
    return buchungLogRepository.findByBuchungIdOrderByGeaendertAmDesc(buchungId);
    }

    @Transactional
    public void umbuchen(Long buchungId, Long benutzerId, Integer mitarbeiterId,
                         LocalDate neuesDatum, LocalTime neueStartUhrzeit) {
        // 1. Buchung laden
        Buchung buchung = buchungRepository.findById(buchungId)
            .orElseThrow(() -> new IllegalArgumentException("Buchung nicht gefunden"));

        // 2. Ownership-Check
        if (!buchung.getBenutzer().getId().equals(benutzerId)) {
            throw new IllegalArgumentException("Zugriff verweigert.");
        }

        // 3. Status-Check: nur AUSSTEHEND darf umgebucht werden
        if (buchung.getStatus() != BuchungStatus.AUSSTEHEND) {
            throw new IllegalStateException("Nur ausstehende Buchungen können umgebucht werden.");
        }

        // 4. Datum in der Zukunft
        if (neuesDatum.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Das neue Datum muss in der Zukunft liegen.");
        }

        // 5. Mitarbeiter laden
        Mitarbeiter mitarbeiter = mitarbeiterRepository.findById(mitarbeiterId)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));

        // 6. Dienstleistung aus bestehender Buchung — bleibt gleich
        Dienstleistung dl = buchung.getDienstleistung();

        // 7. Endzeit berechnen
        LocalTime neueEndUhrzeit = neueStartUhrzeit.plusMinutes(dl.getDauerMinuten());

        // 8. Zeitslot-Kollision prüfen (eigene Buchung ausschliessen)
        if (buchungRepository.isZeitslotBelegt(mitarbeiterId, neuesDatum, neueStartUhrzeit, neueEndUhrzeit)) {
            throw new IllegalStateException("Dieser Zeitslot ist bereits belegt.");
        }

        // 9. Buchung aktualisieren
        buchung.setMitarbeiter(mitarbeiter);
        buchung.setDatum(neuesDatum);
        buchung.setStartUhrzeit(neueStartUhrzeit);
        buchung.setEndUhrzeit(neueEndUhrzeit);
        buchungRepository.save(buchung);

        // 10. Log-Eintrag
        logStatusAenderung(buchung, BuchungStatus.AUSSTEHEND, BuchungStatus.AUSSTEHEND,
                           benutzerId, "Buchung umgebucht auf " + neuesDatum + " " + neueStartUhrzeit);
    }
}
