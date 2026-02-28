package com.projekt.buchungssystem.model;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "mitarbeiter")
public class Mitarbeiter {

    public enum Beschaeftigung { VOLLZEIT, TEILZEIT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String vorname;

    @Column(nullable = false, length = 100)
    private String nachname;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(length = 30)
    private String telefon;

    @Column(nullable = false)
    private Boolean aktiv = true;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Beschaeftigung beschaeftigung;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "mitarbeiter_dienstleistung",
        joinColumns = @JoinColumn(name = "mitarbeiter_id"),
        inverseJoinColumns = @JoinColumn(name = "dienstleistung_id")
    )
    private List<Dienstleistung> dienstleistungen;

    @OneToMany(mappedBy = "mitarbeiter", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Verfuegbarkeit> verfuegbarkeiten;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "benutzer_id")
    private Benutzer benutzerAccount;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getVorname() { return vorname; }
    public void setVorname(String vorname) { this.vorname = vorname; }

    public String getNachname() { return nachname; }
    public void setNachname(String nachname) { this.nachname = nachname; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelefon() { return telefon; }
    public void setTelefon(String telefon) { this.telefon = telefon; }

    public Boolean getAktiv() { return aktiv; }
    public void setAktiv(Boolean aktiv) { this.aktiv = aktiv; }

    public List<Dienstleistung> getDienstleistungen() { return dienstleistungen; }
    public void setDienstleistungen(List<Dienstleistung> dienstleistungen) { this.dienstleistungen = dienstleistungen; }

    public List<Verfuegbarkeit> getVerfuegbarkeiten() { return verfuegbarkeiten; }
    public void setVerfuegbarkeiten(List<Verfuegbarkeit> verfuegbarkeiten) { this.verfuegbarkeiten = verfuegbarkeiten; }

    public Beschaeftigung getBeschaeftigung() { return beschaeftigung; }
    public void setBeschaeftigung(Beschaeftigung beschaeftigung) { this.beschaeftigung = beschaeftigung; }

    public Benutzer getBenutzerAccount() { return benutzerAccount; }
    public void setBenutzerAccount(Benutzer benutzerAccount) { this.benutzerAccount = benutzerAccount; }
}
