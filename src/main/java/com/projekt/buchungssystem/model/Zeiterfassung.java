package com.projekt.buchungssystem.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "zeiterfassung")
public class Zeiterfassung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mitarbeiter_id", nullable = false)
    private Mitarbeiter mitarbeiter;

    @Column(nullable = false)
    private LocalDate datum;

    @Column(name = "start_uhrzeit", nullable = false)
    private LocalTime startUhrzeit;

    @Column(name = "end_uhrzeit")
    private LocalTime endUhrzeit;

    @Column(name = "pause_minuten", nullable = false)
    private Integer pauseMinuten = 0;

    @Column(columnDefinition = "TEXT")
    private String notiz;

    @Column(name = "manuell_bearbeitet", nullable = false)
    private Boolean manuellBearbeitet = false;

    @Column(name = "erstellt_am", nullable = false)
    private LocalDateTime erstelltAm = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Mitarbeiter getMitarbeiter() { return mitarbeiter; }
    public void setMitarbeiter(Mitarbeiter mitarbeiter) { this.mitarbeiter = mitarbeiter; }

    public LocalDate getDatum() { return datum; }
    public void setDatum(LocalDate datum) { this.datum = datum; }

    public LocalTime getStartUhrzeit() { return startUhrzeit; }
    public void setStartUhrzeit(LocalTime startUhrzeit) { this.startUhrzeit = startUhrzeit; }

    public LocalTime getEndUhrzeit() { return endUhrzeit; }
    public void setEndUhrzeit(LocalTime endUhrzeit) { this.endUhrzeit = endUhrzeit; }

    public Integer getPauseMinuten() { return pauseMinuten; }
    public void setPauseMinuten(Integer pauseMinuten) { this.pauseMinuten = pauseMinuten; }

    public String getNotiz() { return notiz; }
    public void setNotiz(String notiz) { this.notiz = notiz; }

    public Boolean getManuellBearbeitet() { return manuellBearbeitet; }
    public void setManuellBearbeitet(Boolean manuellBearbeitet) { this.manuellBearbeitet = manuellBearbeitet; }

    public LocalDateTime getErstelltAm() { return erstelltAm; }
    public void setErstelltAm(LocalDateTime erstelltAm) { this.erstelltAm = erstelltAm; }

    /** Netto-Arbeitszeit als formatierten String, z.B. "7:30 h". Gibt "–" zurück wenn kein Ende gesetzt. */
    public String getNettoFormatiert() {
        if (endUhrzeit == null) return "–";
        long min = java.time.Duration.between(startUhrzeit, endUhrzeit).toMinutes()
                   - (pauseMinuten != null ? pauseMinuten : 0);
        if (min < 0) return "–";
        return String.format("%d:%02d h", min / 60, min % 60);
    }
}
