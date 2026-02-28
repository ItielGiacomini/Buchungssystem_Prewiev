package com.projekt.buchungssystem.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.projekt.buchungssystem.model.Dienstleistung;
import com.projekt.buchungssystem.repository.DienstleistungRepository;

@Service
public class DienstleistungService {

    private final DienstleistungRepository dienstleistungRepository;

    public DienstleistungService(DienstleistungRepository dienstleistungRepository) {
        this.dienstleistungRepository = dienstleistungRepository;
    }

    public List<Dienstleistung> alleAktiven() {
        return dienstleistungRepository.findByAktivTrue();
    }

    public List<Dienstleistung> alle() {
        return dienstleistungRepository.findAll();
    }

    public Optional<Dienstleistung> findById(Integer id) {
        return dienstleistungRepository.findById(id);
    }

    public Dienstleistung speichern(Dienstleistung dienstleistung) {
        return dienstleistungRepository.save(dienstleistung);
    }

    public void deaktivieren(Integer id) {
        Dienstleistung d = dienstleistungRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Dienstleistung nicht gefunden: " + id));
        d.setAktiv(false);
        dienstleistungRepository.save(d);
    }

    public com.projekt.buchungssystem.model.Dienstleistung erstellen(String name, String beschreibung, 
            Integer dauerMinuten, java.math.BigDecimal preis) {
        com.projekt.buchungssystem.model.Dienstleistung d = new com.projekt.buchungssystem.model.Dienstleistung();
        d.setName(name);
        d.setBeschreibung(beschreibung);
        d.setDauerMinuten(dauerMinuten);
        d.setPreis(preis);
        d.setAktiv(true);
        return dienstleistungRepository.save(d);
    }

    public com.projekt.buchungssystem.model.Dienstleistung aktualisieren(Integer id, String name, 
            String beschreibung, Integer dauerMinuten, java.math.BigDecimal preis) {
        com.projekt.buchungssystem.model.Dienstleistung d = dienstleistungRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Dienstleistung nicht gefunden"));
        d.setName(name);
        d.setBeschreibung(beschreibung);
        d.setDauerMinuten(dauerMinuten);
        d.setPreis(preis);
        return dienstleistungRepository.save(d);
    }
}
