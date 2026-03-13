package com.projekt.buchungssystem.service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Dienstleistung;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.repository.MitarbeiterRepository;
import com.projekt.buchungssystem.repository.VerfuegbarkeitRepository;

@Service
@Transactional(readOnly = true)
public class MitarbeiterService {

    private final MitarbeiterRepository mitarbeiterRepository;
    private final VerfuegbarkeitRepository verfuegbarkeitRepository;

    public MitarbeiterService(MitarbeiterRepository mitarbeiterRepository, VerfuegbarkeitRepository verfuegbarkeitRepository) {
        this.mitarbeiterRepository = mitarbeiterRepository;
        this.verfuegbarkeitRepository = verfuegbarkeitRepository;
    }

    @Cacheable("mitarbeiterAktiv")
    public List<Mitarbeiter> alleAktiven() {
        return mitarbeiterRepository.findByAktivTrueMitDienstleistungen();
    }

    @Cacheable("mitarbeiter")
    public List<Mitarbeiter> alle() {
        return mitarbeiterRepository.findAll();
    }

    public long countAktive() {
        return mitarbeiterRepository.countByAktivTrue();
    }

    public Optional<Mitarbeiter> findById(Integer id) {
        return mitarbeiterRepository.findById(id);
    }

    public Optional<Mitarbeiter> findByBenutzerAccount(Benutzer benutzer) {
        return mitarbeiterRepository.findByBenutzerAccount(benutzer);
    }

    public Optional<Mitarbeiter> findByBenutzerAccountEmail(String email) {
        return mitarbeiterRepository.findByBenutzerAccountEmail(email);
    }

    @Transactional
    @CacheEvict(cacheNames = {"mitarbeiter", "mitarbeiterAktiv"}, allEntries = true)
    public Mitarbeiter speichern(Mitarbeiter mitarbeiter) {
        return mitarbeiterRepository.save(mitarbeiter);
    }

    @Transactional
    @CacheEvict(cacheNames = {"mitarbeiter", "mitarbeiterAktiv"}, allEntries = true)
    public void deaktivieren(Integer id) {
        Mitarbeiter m = mitarbeiterRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden: " + id));
        m.setAktiv(false);
        mitarbeiterRepository.save(m);
    }

    @Transactional
    @CacheEvict(cacheNames = {"mitarbeiter", "mitarbeiterAktiv"}, allEntries = true)
    public void aktivieren(Integer id) {
        Mitarbeiter m = mitarbeiterRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden: " + id));
        m.setAktiv(true);
        mitarbeiterRepository.save(m);
    }

    @Transactional
    @CacheEvict(cacheNames = {"mitarbeiter", "mitarbeiterAktiv"}, allEntries = true)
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

    @Transactional
    @CacheEvict(cacheNames = {"mitarbeiter", "mitarbeiterAktiv"}, allEntries = true)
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

    @Transactional
    public void verfuegbarkeitHinzufuegen(Integer mitarbeiterId, Integer wochentag,
            java.time.LocalTime startUhrzeit, java.time.LocalTime endUhrzeit) {
        Mitarbeiter mitarbeiter = mitarbeiterRepository.findById(mitarbeiterId)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        
            // Prüfen ob bereits eine Verfügbarkeit für diesen Wochentag existiert (EXISTS-Query, kein Full-Load)
        if (verfuegbarkeitRepository.existsByMitarbeiterIdAndWochentag(mitarbeiterId, wochentag)) {
            throw new IllegalArgumentException("Für diesen Wochentag existiert bereits eine Verfügbarkeit!");
        }

        com.projekt.buchungssystem.model.Verfuegbarkeit v = new com.projekt.buchungssystem.model.Verfuegbarkeit();
        v.setMitarbeiter(mitarbeiter);
        v.setWochentag(wochentag);
        v.setStartUhrzeit(startUhrzeit);
        v.setEndUhrzeit(endUhrzeit);
        verfuegbarkeitRepository.save(v);
    }

    @Transactional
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