package com.projekt.buchungssystem.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "dienstleistung")
public class Dienstleistung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String beschreibung;

    @Column(name = "dauer_minuten", nullable = false)
    private Integer dauerMinuten;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal preis;

    @Column(nullable = false)
    private Boolean aktiv = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBeschreibung() { return beschreibung; }
    public void setBeschreibung(String beschreibung) { this.beschreibung = beschreibung; }

    public Integer getDauerMinuten() { return dauerMinuten; }
    public void setDauerMinuten(Integer dauerMinuten) { this.dauerMinuten = dauerMinuten; }

    public BigDecimal getPreis() { return preis; }
    public void setPreis(BigDecimal preis) { this.preis = preis; }

    public Boolean getAktiv() { return aktiv; }
    public void setAktiv(Boolean aktiv) { this.aktiv = aktiv; }
}
