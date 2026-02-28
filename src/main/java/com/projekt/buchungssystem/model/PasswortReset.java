package com.projekt.buchungssystem.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "passwort_reset")
public class PasswortReset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "benutzer_id", nullable = false)
    private Benutzer benutzer;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(name = "erstellt_am", nullable = false)
    private LocalDateTime erstelltAm;

    @Column(name = "ablauf_am", nullable = false)
    private LocalDateTime ablaufAm;

    @Column(nullable = false)
    private boolean verwendet;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Benutzer getBenutzer() { return benutzer; }
    public void setBenutzer(Benutzer benutzer) { this.benutzer = benutzer; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public LocalDateTime getErstelltAm() { return erstelltAm; }
    public void setErstelltAm(LocalDateTime erstelltAm) { this.erstelltAm = erstelltAm; }

    public LocalDateTime getAblaufAm() { return ablaufAm; }
    public void setAblaufAm(LocalDateTime ablaufAm) { this.ablaufAm = ablaufAm; }

    public boolean isVerwendet() { return verwendet; }
    public void setVerwendet(boolean verwendet) { this.verwendet = verwendet; }
}
