package com.projekt.buchungssystem.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "buchung")
// Hinweis: Die DB-Tabelle hat eine generierte Spalte `slot_schluessel` mit UNIQUE INDEX,
// die Doppelbuchungen desselben Zeitslots verhindert (stornierte Buchungen werden ausgenommen).
// Siehe: src/main/resources/db/migration_race_condition_fix.sql
public class Buchung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private Benutzer benutzer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mitarbeiter_id", nullable = false)
    private Mitarbeiter mitarbeiter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dienstleistung_id", nullable = false)
    private Dienstleistung dienstleistung;

    @Column(nullable = false)
    private LocalDate datum;

    @Column(name = "start_uhrzeit", nullable = false)
    private LocalTime startUhrzeit;

    @Column(name = "end_uhrzeit", nullable = false)
    private LocalTime endUhrzeit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BuchungStatus status = BuchungStatus.AUSSTEHEND;

    @Column(columnDefinition = "TEXT")
    private String notizen;

    @Column(name = "erstellt_am")
    private LocalDateTime erstelltAm = LocalDateTime.now();

    @Column(name = "aktualisiert_am")
    private LocalDateTime aktualisiertAm = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.aktualisiertAm = LocalDateTime.now();
    }

    public enum BuchungStatus {
        AUSSTEHEND, BESTAETIGT, ABGESCHLOSSEN, STORNIERT, AUSGEFALLEN
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Benutzer getBenutzer() { return benutzer; }
    public void setBenutzer(Benutzer benutzer) { this.benutzer = benutzer; }

    public Mitarbeiter getMitarbeiter() { return mitarbeiter; }
    public void setMitarbeiter(Mitarbeiter mitarbeiter) { this.mitarbeiter = mitarbeiter; }

    public Dienstleistung getDienstleistung() { return dienstleistung; }
    public void setDienstleistung(Dienstleistung dienstleistung) { this.dienstleistung = dienstleistung; }

    public LocalDate getDatum() { return datum; }
    public void setDatum(LocalDate datum) { this.datum = datum; }

    public LocalTime getStartUhrzeit() { return startUhrzeit; }
    public void setStartUhrzeit(LocalTime startUhrzeit) { this.startUhrzeit = startUhrzeit; }

    public LocalTime getEndUhrzeit() { return endUhrzeit; }
    public void setEndUhrzeit(LocalTime endUhrzeit) { this.endUhrzeit = endUhrzeit; }

    public BuchungStatus getStatus() { return status; }
    public void setStatus(BuchungStatus status) { this.status = status; }

    public String getNotizen() { return notizen; }
    public void setNotizen(String notizen) { this.notizen = notizen; }

    public LocalDateTime getErstelltAm() { return erstelltAm; }
    public void setErstelltAm(LocalDateTime erstelltAm) { this.erstelltAm = erstelltAm; }

    public LocalDateTime getAktualisiertAm() { return aktualisiertAm; }
    public void setAktualisiertAm(LocalDateTime aktualisiertAm) { this.aktualisiertAm = aktualisiertAm; }

    public String getAnzeigeStatus() {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        // Manuelle Endstatus haben immer Vorrang
        if (status == BuchungStatus.STORNIERT) return "storniert";
        if (status == BuchungStatus.AUSGEFALLEN) return "ausgefallen";
        if (status == BuchungStatus.ABGESCHLOSSEN) return "abgeschlossen";

        // Vergangene Tage
        if (datum.isBefore(today)) {
            if (status == BuchungStatus.AUSSTEHEND) return "ausgefallen"; // Nie bestätigt → ausgefallen
            return "abgeschlossen";
        }

        // Zukünftige Tage
        if (datum.isAfter(today)) {
            if (status == BuchungStatus.BESTAETIGT) return "bestaetigt";
            return "ausstehend";
        }

        // Heute
        LocalTime graceEnde = startUhrzeit.plusMinutes(15);
        LocalTime effektivesEnde = (endUhrzeit != null) ? endUhrzeit : startUhrzeit.plusMinutes(60);

        if (now.isBefore(startUhrzeit)) return "heute"; // Noch nicht gestartet

        if (now.isBefore(graceEnde)) {
            // Innerhalb der 15-Minuten-Kulanzzeit
            if (status == BuchungStatus.BESTAETIGT) return "laueft";
            return "heute"; // Noch im Wartestatus
        }

        // Nach 15 Minuten ohne Rückmeldung
        if (now.isBefore(effektivesEnde)) {
            if (status == BuchungStatus.AUSSTEHEND) return "ausgefallen"; // Kein Zeichen des Kunden → ausgefallen
            if (status == BuchungStatus.BESTAETIGT) return "laueft"; // Läuft regulär
        }

        // Nach Terminende
        if (status == BuchungStatus.AUSSTEHEND) return "ausgefallen";
        return "abgeschlossen";
    }

    public String getAnzeigeStatusLabel() {
        return switch (getAnzeigeStatus()) {
            case "storniert" -> "Storniert";
            case "ausgefallen" -> "Ausgefallen";
            case "heute" -> "Heute";
            case "laueft" -> "Läuft";
            case "bestaetigt" -> "Bestätigt";
            case "abgeschlossen" -> "Abgeschlossen";
            default -> "Ausstehend";
        };
    }

    public boolean isAktionErlaubt(String aktion) {
        // Prüft den echten DB-Status, nicht den berechneten Anzeigestatus
        // So kann z.B. ein später erschienener Kunde noch bestätigt werden
        return switch (aktion) {
            case "bestaetigen" -> status == BuchungStatus.AUSSTEHEND;
            case "stornieren" -> status == BuchungStatus.AUSSTEHEND || status == BuchungStatus.BESTAETIGT;
            case "abschliessen" -> status == BuchungStatus.BESTAETIGT && datum.isEqual(LocalDate.now()) && !LocalTime.now().isBefore(startUhrzeit);
            default -> false;
        };
    }
}
