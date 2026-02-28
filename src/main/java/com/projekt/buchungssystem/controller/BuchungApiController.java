package com.projekt.buchungssystem.controller;

import com.projekt.buchungssystem.model.Buchung.BuchungStatus;
import com.projekt.buchungssystem.model.Dienstleistung;
import com.projekt.buchungssystem.model.Verfuegbarkeit;
import com.projekt.buchungssystem.repository.BuchungRepository;
import com.projekt.buchungssystem.repository.DienstleistungRepository;
import com.projekt.buchungssystem.repository.VerfuegbarkeitRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;

@RestController
@RequestMapping("/api/buchungen")
public class BuchungApiController {

    private final VerfuegbarkeitRepository verfuegbarkeitRepository;
    private final BuchungRepository buchungRepository;
    private final DienstleistungRepository dienstleistungRepository;

    public BuchungApiController(VerfuegbarkeitRepository verfuegbarkeitRepository,
                                BuchungRepository buchungRepository,
                                DienstleistungRepository dienstleistungRepository) {
        this.verfuegbarkeitRepository = verfuegbarkeitRepository;
        this.buchungRepository = buchungRepository;
        this.dienstleistungRepository = dienstleistungRepository;
    }

    /**
     * Monatliche Verfügbarkeit pro Tag.
     * GET /api/buchungen/verfuegbarkeit?mitarbeiterIds=1,2&dienstleistungId=3&monat=2026-02
     * Response: { "2026-02-15": { "frei": 5, "gesamt": 8 }, ... }
     */
    @GetMapping("/verfuegbarkeit")
    public Map<String, Map<String, Integer>> getMonatVerfuegbarkeit(
            @RequestParam List<Integer> mitarbeiterIds,
            @RequestParam Integer dienstleistungId,
            @RequestParam String monat) {

        Dienstleistung dl = dienstleistungRepository.findById(dienstleistungId)
                .orElseThrow(() -> new IllegalArgumentException("Dienstleistung nicht gefunden"));
        int dauerMinuten = dl.getDauerMinuten();
        YearMonth ym = YearMonth.parse(monat);
        Map<String, Map<String, Integer>> result = new LinkedHashMap<>();

        for (int tag = 1; tag <= ym.lengthOfMonth(); tag++) {
            LocalDate datum = ym.atDay(tag);
            int wochentag = datum.getDayOfWeek().getValue(); // 1=Mo, 7=So
            int gesamtFrei = 0;
            int gesamtSlots = 0;

            for (Integer mid : mitarbeiterIds) {
                List<Verfuegbarkeit> vList = verfuegbarkeitRepository
                        .findByMitarbeiterIdAndWochentag(mid, wochentag);

                for (Verfuegbarkeit v : vList) {
                    int arbMinuten = (int) Duration.between(
                            v.getStartUhrzeit(), v.getEndUhrzeit()).toMinutes();
                    int totalSlots = dauerMinuten > 0 ? arbMinuten / dauerMinuten : 0;

                    long belegt = buchungRepository.findByMitarbeiterIdAndDatum(mid, datum)
                            .stream()
                            .filter(b -> b.getStatus() != BuchungStatus.STORNIERT)
                            .count();

                    gesamtSlots += totalSlots;
                    gesamtFrei += Math.max(0, totalSlots - (int) belegt);
                }
            }

            if (gesamtSlots > 0) {
                Map<String, Integer> tagesInfo = new HashMap<>();
                tagesInfo.put("frei", gesamtFrei);
                tagesInfo.put("gesamt", gesamtSlots);
                result.put(datum.toString(), tagesInfo);
            }
        }
        return result;
    }

    /**
     * Zeitslots für einen spezifischen Tag.
     * GET /api/buchungen/zeitslots-tag?mitarbeiterIds=1,2&dienstleistungId=3&datum=2026-02-15
     * Response: [{ "uhrzeit": "09:00", "verfuegbar": true, "mitarbeiterId": 1 }, ...]
     */
    @GetMapping("/zeitslots-tag")
    public List<Map<String, Object>> getTagZeitslots(
            @RequestParam List<Integer> mitarbeiterIds,
            @RequestParam Integer dienstleistungId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datum) {

        Dienstleistung dl = dienstleistungRepository.findById(dienstleistungId)
                .orElseThrow(() -> new IllegalArgumentException("Dienstleistung nicht gefunden"));
        int dauer = dl.getDauerMinuten();
        int wochentag = datum.getDayOfWeek().getValue();

        // Alle möglichen Slot-Zeiten sammeln (sortiert)
        TreeSet<LocalTime> alleSlots = new TreeSet<>();
        for (Integer mid : mitarbeiterIds) {
            for (Verfuegbarkeit v : verfuegbarkeitRepository
                    .findByMitarbeiterIdAndWochentag(mid, wochentag)) {
                LocalTime t = v.getStartUhrzeit();
                while (!t.plusMinutes(dauer).isAfter(v.getEndUhrzeit())) {
                    alleSlots.add(t);
                    t = t.plusMinutes(dauer);
                }
            }
        }

        // Pro Slot: ersten verfügbaren Mitarbeiter finden
        Map<LocalTime, Integer> slotMitarbeiter = new LinkedHashMap<>();
        for (LocalTime slotStart : alleSlots) {
            LocalTime slotEnd = slotStart.plusMinutes(dauer);
            for (Integer mid : mitarbeiterIds) {
                // Prüfen ob dieser Mitarbeiter an diesem Tag arbeitet
                boolean arbeitetHeute = verfuegbarkeitRepository
                        .findByMitarbeiterIdAndWochentag(mid, wochentag)
                        .stream()
                        .anyMatch(v -> !slotStart.isBefore(v.getStartUhrzeit())
                                && !slotEnd.isAfter(v.getEndUhrzeit()));
                if (!arbeitetHeute) continue;

                boolean belegt = buchungRepository.isZeitslotBelegt(mid, datum, slotStart, slotEnd);
                if (!belegt) {
                    slotMitarbeiter.putIfAbsent(slotStart, mid);
                    break;
                }
            }
        }

        // Ergebnis-Liste aufbauen
        List<Map<String, Object>> result = new ArrayList<>();
        for (LocalTime slotStart : alleSlots) {
            Map<String, Object> slot = new LinkedHashMap<>();
            slot.put("uhrzeit", slotStart.toString());
            slot.put("verfuegbar", slotMitarbeiter.containsKey(slotStart));
            slot.put("mitarbeiterId", slotMitarbeiter.getOrDefault(slotStart, -1));
            result.add(slot);
        }
        return result;
    }
}
