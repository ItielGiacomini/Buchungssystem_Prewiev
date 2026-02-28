package com.projekt.buchungssystem.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "buchung_log")
public class BuchungLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "buchung_id", nullable = false)
    private Buchung buchung;

    @Column(name = "alter_status", length = 50)
    private String alterStatus;

    @Column(name = "neuer_status", length = 50)
    private String neuerStatus;

    @Column(name = "geaendert_von")
    private Long geaendertVon;

    @Column(name = "geaendert_am")
    private LocalDateTime geaendertAm = LocalDateTime.now();

    @Column(columnDefinition = "TEXT")
    private String kommentar;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Buchung getBuchung() { return buchung; }
    public void setBuchung(Buchung buchung) { this.buchung = buchung; }

    public String getAlterStatus() { return alterStatus; }
    public void setAlterStatus(String alterStatus) { this.alterStatus = alterStatus; }

    public String getNeuerStatus() { return neuerStatus; }
    public void setNeuerStatus(String neuerStatus) { this.neuerStatus = neuerStatus; }

    public Long getGeaendertVon() { return geaendertVon; }
    public void setGeaendertVon(Long geaendertVon) { this.geaendertVon = geaendertVon; }

    public LocalDateTime getGeaendertAm() { return geaendertAm; }
    public void setGeaendertAm(LocalDateTime geaendertAm) { this.geaendertAm = geaendertAm; }

    public String getKommentar() { return kommentar; }
    public void setKommentar(String kommentar) { this.kommentar = kommentar; }
}
