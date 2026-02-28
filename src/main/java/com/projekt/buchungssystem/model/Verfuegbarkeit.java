package com.projekt.buchungssystem.model;

import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "verfuegbarkeit")
public class Verfuegbarkeit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mitarbeiter_id", nullable = false)
    private Mitarbeiter mitarbeiter;

    @Column(nullable = false)
    private Integer wochentag;

    @Column(name = "start_uhrzeit", nullable = false)
    private LocalTime startUhrzeit;

    @Column(name = "end_uhrzeit", nullable = false)
    private LocalTime endUhrzeit;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Mitarbeiter getMitarbeiter() { return mitarbeiter; }
    public void setMitarbeiter(Mitarbeiter mitarbeiter) { this.mitarbeiter = mitarbeiter; }

    public Integer getWochentag() { return wochentag; }
    public void setWochentag(Integer wochentag) { this.wochentag = wochentag; }

    public LocalTime getStartUhrzeit() { return startUhrzeit; }
    public void setStartUhrzeit(LocalTime startUhrzeit) { this.startUhrzeit = startUhrzeit; }

    public LocalTime getEndUhrzeit() { return endUhrzeit; }
    public void setEndUhrzeit(LocalTime endUhrzeit) { this.endUhrzeit = endUhrzeit; }
}
