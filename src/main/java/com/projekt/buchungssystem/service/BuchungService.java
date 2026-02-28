package com.projekt.buchungssystem.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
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

    public List<Buchung> alle() {
        return buchungRepository.findAll();
    }

    public List<Buchung> findByBenutzer(Long benutzerId) {
        return buchungRepository.findByBenutzerId(benutzerId);
    }

    public List<Buchung> findByMitarbeiter(Integer mitarbeiterId) {
        return buchungRepository.findByMitarbeiterId(mitarbeiterId);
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
        
        Buchung gespeichert = buchungRepository.save(buchung);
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
        Buchung buchung = buchungRepository.findById(buchungId)
        .orElseThrow(() -> new IllegalArgumentException("Buchung nicht gefunden"));
        
        Buchung gespeichert = statusAendern(buchungId, BuchungStatus.STORNIERT, geaendertVon, "Buchung storniert");
        
        
        // Stornierungsmail senden
        emailService.buchungStorniert(buchung);

        return gespeichert;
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
}
