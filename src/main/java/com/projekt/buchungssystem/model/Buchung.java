package com.projekt.buchungssystem.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "buchung")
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
        AUSSTEHEND, BESTAETIGT, ABGESCHLOSSEN, STORNIERT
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
}
