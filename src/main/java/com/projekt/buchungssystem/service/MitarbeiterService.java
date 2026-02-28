package com.projekt.buchungssystem.service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projekt.buchungssystem.model.Dienstleistung;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.repository.MitarbeiterRepository;
import com.projekt.buchungssystem.repository.VerfuegbarkeitRepository;

@Service
public class MitarbeiterService {

    private final MitarbeiterRepository mitarbeiterRepository;
    private final VerfuegbarkeitRepository verfuegbarkeitRepository;

    public MitarbeiterService(MitarbeiterRepository mitarbeiterRepository, VerfuegbarkeitRepository verfuegbarkeitRepository) {
        this.mitarbeiterRepository = mitarbeiterRepository;
        this.verfuegbarkeitRepository = verfuegbarkeitRepository;
    }

    public List<Mitarbeiter> alleAktiven() {
        return mitarbeiterRepository.findByAktivTrue();
    }

    public List<Mitarbeiter> alle() {
        return mitarbeiterRepository.findAll();
    }

    public Optional<Mitarbeiter> findById(Integer id) {
        return mitarbeiterRepository.findById(id);
    }

    public Mitarbeiter speichern(Mitarbeiter mitarbeiter) {
        return mitarbeiterRepository.save(mitarbeiter);
    }

    public void deaktivieren(Integer id) {
        Mitarbeiter m = mitarbeiterRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden: " + id));
        m.setAktiv(false);
        mitarbeiterRepository.save(m);
    }

    public void aktivieren(Integer id) {
        Mitarbeiter m = mitarbeiterRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden: " + id));
        m.setAktiv(true);
        mitarbeiterRepository.save(m);
    }

    public Mitarbeiter erstellen(String vorname, String nachname, String email, String telefon, Mitarbeiter.Beschaeftigung beschaeftigung) {
        Mitarbeiter m = new Mitarbeiter();
        m.setVorname(vorname);
        m.setNachname(nachname);
        m.setEmail(email);
        m.setTelefon(telefon);
        m.setAktiv(true);
        m.setBeschaeftigung(beschaeftigung);
        return mitarbeiterRepository.save(m);
    }

    public Mitarbeiter aktualisieren(Integer id, String vorname, String nachname, String email, String telefon, Mitarbeiter.Beschaeftigung beschaeftigung) {
        Mitarbeiter m = mitarbeiterRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        m.setVorname(vorname);
        m.setNachname(nachname);
        m.setEmail(email);
        m.setTelefon(telefon);
        m.setBeschaeftigung(beschaeftigung);
        return mitarbeiterRepository.save(m);
    }
    public List<com.projekt.buchungssystem.model.Verfuegbarkeit> findVerfuegbarkeiten(Integer mitarbeiterId) {
    return verfuegbarkeitRepository.findByMitarbeiterId(mitarbeiterId);
    }

    public void verfuegbarkeitHinzufuegen(Integer mitarbeiterId, Integer wochentag,
            java.time.LocalTime startUhrzeit, java.time.LocalTime endUhrzeit) {
        Mitarbeiter mitarbeiter = mitarbeiterRepository.findById(mitarbeiterId)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        
            // Prüfen ob bereits eine Verfügbarkeit für diesen Wochentag existiert
        boolean bereitsVorhanden = verfuegbarkeitRepository
            .findByMitarbeiterId(mitarbeiterId)
            .stream()
            .anyMatch(v -> v.getWochentag().equals(wochentag));

        if (bereitsVorhanden) {
            throw new IllegalArgumentException("Für diesen Wochentag existiert bereits eine Verfügbarkeit!");
        }

        com.projekt.buchungssystem.model.Verfuegbarkeit v = new com.projekt.buchungssystem.model.Verfuegbarkeit();
        v.setMitarbeiter(mitarbeiter);
        v.setWochentag(wochentag);
        v.setStartUhrzeit(startUhrzeit);
        v.setEndUhrzeit(endUhrzeit);
        verfuegbarkeitRepository.save(v);
    }

    public void verfuegbarkeitLoeschen(Integer verfuegbarkeitId) {
        verfuegbarkeitRepository.deleteById(verfuegbarkeitId);
    }

    @Transactional(readOnly = true)
    public List<Dienstleistung> findDienstleistungen(Integer mitarbeiterId) {
        return mitarbeiterRepository.findById(mitarbeiterId)
            .map(Mitarbeiter::getDienstleistungen)
            .orElse(Collections.emptyList());
    }
}