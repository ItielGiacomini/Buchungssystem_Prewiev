package com.projekt.buchungssystem.service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.model.Rolle;
import com.projekt.buchungssystem.repository.BenutzerRepository;
import com.projekt.buchungssystem.repository.BuchungLogRepository;
import com.projekt.buchungssystem.repository.BuchungRepository;
import com.projekt.buchungssystem.repository.MitarbeiterRepository;
import com.projekt.buchungssystem.repository.PasswortResetRepository;
import com.projekt.buchungssystem.repository.RolleRepository;

@Service
@Transactional(readOnly = true)
public class BenutzerService {

    private static final Logger log = LoggerFactory.getLogger(BenutzerService.class);

    private final BenutzerRepository benutzerRepository;
    private final RolleRepository rolleRepository;
    private final PasswordEncoder passwordEncoder;
    private final BuchungRepository buchungRepository;
    private final BuchungLogRepository buchungLogRepository;
    private final PasswortResetRepository passwortResetRepository;
    private final MitarbeiterRepository mitarbeiterRepository;
    private final EmailService emailService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public BenutzerService(BenutzerRepository benutzerRepository,
                           RolleRepository rolleRepository,
                           PasswordEncoder passwordEncoder,
                           BuchungRepository buchungRepository,
                           BuchungLogRepository buchungLogRepository,
                           PasswortResetRepository passwortResetRepository,
                           MitarbeiterRepository mitarbeiterRepository,
                           EmailService emailService) {
        this.benutzerRepository = benutzerRepository;
        this.rolleRepository = rolleRepository;
        this.passwordEncoder = passwordEncoder;
        this.buchungRepository = buchungRepository;
        this.buchungLogRepository = buchungLogRepository;
        this.passwortResetRepository = passwortResetRepository;
        this.mitarbeiterRepository = mitarbeiterRepository;
        this.emailService = emailService;
    }

    public List<Benutzer> alleBenutzer() {
        return benutzerRepository.findAll();
    }

    public long countAktive() {
        return benutzerRepository.countByAktivTrue();
    }

    public Optional<Benutzer> findById(Long id) {
        return benutzerRepository.findById(id);
    }

    public Optional<Benutzer> findByEmail(String email) {
        return benutzerRepository.findByEmail(email);
    }

    @Transactional
    public Benutzer registrieren(String vorname, String nachname, String email, String passwort, String telefon) {
        if (benutzerRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Registrierung konnte nicht abgeschlossen werden.");
        }
        if (passwort == null || passwort.length() < 8) {
            throw new IllegalArgumentException("Das Passwort muss mindestens 8 Zeichen haben.");
        }
        if (passwort.length() > 128) {
            throw new IllegalArgumentException("Das Passwort darf maximal 128 Zeichen haben.");
        }
        Rolle kundeRolle = rolleRepository.findByName("KUNDE");
        if (kundeRolle == null) {
            throw new IllegalStateException("Rolle 'KUNDE' nicht in der Datenbank gefunden.");
        }
        Benutzer benutzer = new Benutzer();
        benutzer.setVorname(vorname);
        benutzer.setNachname(nachname);
        benutzer.setEmail(email);
        benutzer.setPasswortHash(passwordEncoder.encode(passwort));
        benutzer.setTelefon(telefon);
        benutzer.setRolle(kundeRolle);
        benutzer.setAktiv(true);

        Benutzer gespeichert = benutzerRepository.save(benutzer);
        log.info("Registrierung: {}", email);
        return gespeichert;
    }

    @Transactional
    public void deaktivieren(Long id) {
        Benutzer benutzer = benutzerRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Benutzer nicht gefunden: " + id));
        benutzer.setAktiv(false);
        benutzerRepository.save(benutzer);
    }

    @Transactional
    public void passwortAendern(Long benutzerId, String altesPasswort, String neuesPasswort) {
        Benutzer benutzer = benutzerRepository.findById(benutzerId)
            .orElseThrow(() -> new IllegalArgumentException("Benutzer nicht gefunden"));

        if (!passwordEncoder.matches(altesPasswort, benutzer.getPasswortHash())) {
            throw new IllegalArgumentException("Das aktuelle Passwort ist falsch.");
        }
        if (neuesPasswort.length() < 8) {
            throw new IllegalArgumentException("Das neue Passwort muss mindestens 8 Zeichen haben.");
        }
        if (neuesPasswort.length() > 128) {
            throw new IllegalArgumentException("Das Passwort darf maximal 128 Zeichen haben.");
        }
        benutzer.setPasswortHash(passwordEncoder.encode(neuesPasswort));
        benutzerRepository.save(benutzer);
    }

    @Transactional
    public void profilAktualisieren(Long benutzerId, String vorname, String nachname, String telefon) {
        Benutzer benutzer = benutzerRepository.findById(benutzerId)
            .orElseThrow(() -> new IllegalArgumentException("Benutzer nicht gefunden"));
        benutzer.setVorname(vorname);
        benutzer.setNachname(nachname);
        benutzer.setTelefon(telefon);
        benutzerRepository.save(benutzer);
    }

    @Transactional
    public void passwortResetAnfordern(String email) {
        Optional<Benutzer> benutzerOpt = benutzerRepository.findByEmail(email);
        if (benutzerOpt.isEmpty()) return; // Kein Fehler ausgeben aus Sicherheitsgründen

        Benutzer benutzer = benutzerOpt.get();

        // Alte, noch nicht verwendete Token ungültig machen (verhindert Token-Flooding)
        passwortResetRepository.deleteByBenutzerAndVerwendetFalse(benutzer);

        String token = java.util.UUID.randomUUID().toString();

        com.projekt.buchungssystem.model.PasswortReset reset = new com.projekt.buchungssystem.model.PasswortReset();
        reset.setBenutzer(benutzer);
        reset.setToken(token);
        reset.setErstelltAm(java.time.LocalDateTime.now());
        reset.setAblaufAm(java.time.LocalDateTime.now().plusHours(1));
        reset.setVerwendet(false);
        passwortResetRepository.save(reset);

        String resetLink = baseUrl + "/passwort-reset?token=" + token;
        emailService.passwortResetLink(email, resetLink);
    }

    @Transactional
    public boolean passwortZuruecksetzen(String token, String neuesPasswort) {
        if (neuesPasswort == null || neuesPasswort.length() < 8) {
            throw new IllegalArgumentException("Das neue Passwort muss mindestens 8 Zeichen haben.");
        }
        if (neuesPasswort.length() > 128) {
            throw new IllegalArgumentException("Das Passwort darf maximal 128 Zeichen haben.");
        }

        Optional<com.projekt.buchungssystem.model.PasswortReset> resetOpt = passwortResetRepository.findByToken(token);
        if (resetOpt.isEmpty()) return false;

        com.projekt.buchungssystem.model.PasswortReset reset = resetOpt.get();
        if (reset.isVerwendet() || reset.getAblaufAm().isBefore(java.time.LocalDateTime.now())) return false;

        Benutzer benutzer = reset.getBenutzer();
        benutzer.setPasswortHash(passwordEncoder.encode(neuesPasswort));
        benutzerRepository.save(benutzer);

        reset.setVerwendet(true);
        passwortResetRepository.save(reset);
        return true;
    }

    @Transactional
    public Benutzer mitarbeiterAccountErstellen(Integer mitarbeiterId, String email, String passwort) {
        Mitarbeiter mitarbeiter = mitarbeiterRepository.findById(mitarbeiterId)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        if (mitarbeiter.getBenutzerAccount() != null) {
            throw new IllegalStateException("Für diesen Mitarbeiter existiert bereits ein Account.");
        }
        if (benutzerRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("E-Mail bereits vergeben: " + email);
        }
        Rolle rolle = rolleRepository.findByName("MITARBEITER");
        if (rolle == null) {
            throw new IllegalStateException("Rolle 'MITARBEITER' nicht in der Datenbank gefunden.");
        }
        Benutzer b = new Benutzer();
        b.setVorname(mitarbeiter.getVorname());
        b.setNachname(mitarbeiter.getNachname());
        b.setEmail(email);
        b.setPasswortHash(passwordEncoder.encode(passwort));
        b.setTelefon(mitarbeiter.getTelefon());
        b.setRolle(rolle);
        b.setAktiv(true);
        b = benutzerRepository.save(b);

        mitarbeiter.setBenutzerAccount(b);
        mitarbeiterRepository.save(mitarbeiter);
        return b;
    }

    /**
     * Entfernt den Login-Account eines Mitarbeiters (trennt Verknüpfung + löscht Benutzer).
     */
    @Transactional
    public void mitarbeiterAccountLoeschen(Integer mitarbeiterId) {
        Mitarbeiter mitarbeiter = mitarbeiterRepository.findById(mitarbeiterId)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        Benutzer benutzer = mitarbeiter.getBenutzerAccount();
        if (benutzer == null) {
            throw new IllegalStateException("Dieser Mitarbeiter hat keinen Login-Account.");
        }
        mitarbeiter.setBenutzerAccount(null);
        mitarbeiterRepository.save(mitarbeiter);
        passwortResetRepository.deleteByBenutzerEmail(benutzer.getEmail());
        benutzerRepository.delete(benutzer);
    }

    /**
     * Löscht ein Benutzerkonto vollständig (DSGVO Art. 17 – Recht auf Löschung).
     * Löscht in der richtigen Reihenfolge: BuchungLogs → Buchungen → PasswortResets → Benutzer.
     */
    @Transactional
    public void kontoLoeschen(Long benutzerId) {
        Benutzer benutzer = benutzerRepository.findById(benutzerId)
            .orElseThrow(() -> new IllegalArgumentException("Benutzer nicht gefunden"));

        if ("ADMIN".equals(benutzer.getRolle().getName())) {
            throw new IllegalStateException("Admin-Konten können nicht selbst gelöscht werden.");
        }

        // 1. Alle Buchungen des Nutzers laden
        List<Buchung> buchungen = buchungRepository.findByBenutzerId(benutzerId);

        // 2. BuchungLog-Einträge für diese Buchungen löschen (Batch-Delete statt N+1)
        if (!buchungen.isEmpty()) {
            List<Long> buchungIds = buchungen.stream().map(Buchung::getId).collect(Collectors.toList());
            buchungLogRepository.deleteByBuchungIdIn(buchungIds);
        }

        // 3. Buchungen löschen
        buchungRepository.deleteAll(buchungen);

        // 4. Passwort-Reset-Token löschen
        passwortResetRepository.deleteByBenutzerEmail(benutzer.getEmail());

        // 5. Benutzer löschen
        log.info("DSGVO-Löschung: userId={}", benutzerId);
        benutzerRepository.delete(benutzer);
    }
}
