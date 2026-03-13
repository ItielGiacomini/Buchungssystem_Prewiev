package com.projekt.buchungssystem.controller;

import com.projekt.buchungssystem.dto.response.VerfuegbarkeitTagResponse;
import com.projekt.buchungssystem.dto.response.ZeitslotResponse;
import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Dienstleistung;
import com.projekt.buchungssystem.model.SlotHold;
import com.projekt.buchungssystem.model.Verfuegbarkeit;
import com.projekt.buchungssystem.repository.BuchungRepository;
import com.projekt.buchungssystem.repository.DienstleistungRepository;
import com.projekt.buchungssystem.repository.VerfuegbarkeitRepository;
import com.projekt.buchungssystem.service.SlotHoldService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpSession;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/buchungen")
@Tag(name = "Buchungen", description = "API für Buchungsverwaltung, Verfügbarkeit und Zeitslots")
public class BuchungApiController {

    private final VerfuegbarkeitRepository verfuegbarkeitRepository;
    private final BuchungRepository buchungRepository;
    private final DienstleistungRepository dienstleistungRepository;
    private final SlotHoldService slotHoldService;

    public BuchungApiController(VerfuegbarkeitRepository verfuegbarkeitRepository,
                                BuchungRepository buchungRepository,
                                DienstleistungRepository dienstleistungRepository,
                                SlotHoldService slotHoldService) {
        this.verfuegbarkeitRepository = verfuegbarkeitRepository;
        this.buchungRepository = buchungRepository;
        this.dienstleistungRepository = dienstleistungRepository;
        this.slotHoldService = slotHoldService;
    }

    /**
     * Monatliche Verfügbarkeit pro Tag.
     * GET /api/buchungen/verfuegbarkeit?mitarbeiterIds=1,2&dienstleistungId=3&monat=2026-02
     * Response: { "2026-02-15": { "frei": 5, "gesamt": 8 }, ... }
     */
    @GetMapping("/verfuegbarkeit")
    @Operation(
        summary = "Monatliche Verfügbarkeit",
        description = "Gibt für jeden Tag im Monat die Anzahl freier und gesamt verfügbarer Slots zurück."
    )
    public Map<String, VerfuegbarkeitTagResponse> getMonatVerfuegbarkeit(
            @Parameter(description = "Kommagetrennte Mitarbeiter-IDs")
            @RequestParam List<Integer> mitarbeiterIds,
            @Parameter(description = "ID der Dienstleistung")
            @RequestParam Integer dienstleistungId,
            @Parameter(description = "Monat im Format YYYY-MM")
            @RequestParam String monat,
            HttpSession session) {

        if (mitarbeiterIds.size() > 50) {
            throw new IllegalArgumentException("Maximal 50 Mitarbeiter-IDs erlaubt.");
        }
        Dienstleistung dl = dienstleistungRepository.findById(dienstleistungId)
                .orElseThrow(() -> new IllegalArgumentException("Dienstleistung nicht gefunden"));
        int dauerMinuten = dl.getDauerMinuten();
        YearMonth ym = YearMonth.parse(monat);

        List<Verfuegbarkeit> alleVerfuegbarkeiten =
                verfuegbarkeitRepository.findByMitarbeiterIdIn(mitarbeiterIds);

        Map<String, List<Verfuegbarkeit>> verfMap = alleVerfuegbarkeiten.stream()
                .collect(Collectors.groupingBy(
                        v -> v.getMitarbeiter().getId() + "_" + v.getWochentag()));

        List<Buchung> alleBuchungen = buchungRepository.findByMitarbeiterIdsAndDatumBetween(
                mitarbeiterIds, ym.atDay(1), ym.atEndOfMonth());

        Map<String, Long> buchungCount = alleBuchungen.stream()
                .collect(Collectors.groupingBy(
                        b -> b.getMitarbeiter().getId() + "_" + b.getDatum(),
                        Collectors.counting()));

        List<SlotHold> holds = slotHoldService.findActiveInMonat(
                mitarbeiterIds, ym.atDay(1), ym.atEndOfMonth(), session.getId());

        Map<String, Long> holdCount = holds.stream()
                .collect(Collectors.groupingBy(
                        h -> h.getMitarbeiterId() + "_" + h.getDatum(),
                        Collectors.counting()));

        Map<String, VerfuegbarkeitTagResponse> result = new LinkedHashMap<>();
        for (int tag = 1; tag <= ym.lengthOfMonth(); tag++) {
            LocalDate datum = ym.atDay(tag);
            int wochentag = datum.getDayOfWeek().getValue();
            int gesamtFrei = 0;
            int gesamtSlots = 0;

            for (Integer mid : mitarbeiterIds) {
                List<Verfuegbarkeit> vList = verfMap.getOrDefault(mid + "_" + wochentag, List.of());
                for (Verfuegbarkeit v : vList) {
                    int arbMinuten = (int) Duration.between(
                            v.getStartUhrzeit(), v.getEndUhrzeit()).toMinutes();
                    int totalSlots = dauerMinuten > 0 ? arbMinuten / dauerMinuten : 0;
                    long belegt = buchungCount.getOrDefault(mid + "_" + datum, 0L);
                    long gehalten = holdCount.getOrDefault(mid + "_" + datum, 0L);
                    gesamtSlots += totalSlots;
                    gesamtFrei += Math.max(0, totalSlots - (int) belegt - (int) gehalten);
                }
            }

            if (gesamtSlots > 0) {
                result.put(datum.toString(), new VerfuegbarkeitTagResponse(gesamtFrei, gesamtSlots));
            }
        }
        return result;
    }

    /**
     * Zeitslots für einen spezifischen Tag.
     * GET /api/buchungen/zeitslots-tag?mitarbeiterIds=1,2&dienstleistungId=3&datum=2026-02-15
     */
    @GetMapping("/zeitslots-tag")
    @Operation(
        summary = "Zeitslots für einen Tag",
        description = "Gibt alle möglichen Zeitslots für einen bestimmten Tag zurück, mit Verfügbarkeitsinfo und Mitarbeiter-ID."
    )
    public List<ZeitslotResponse> getTagZeitslots(
            @Parameter(description = "Kommagetrennte Mitarbeiter-IDs")
            @RequestParam List<Integer> mitarbeiterIds,
            @Parameter(description = "ID der Dienstleistung")
            @RequestParam Integer dienstleistungId,
            @Parameter(description = "Datum im ISO-Format (YYYY-MM-DD)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datum,
            HttpSession session) {

        if (mitarbeiterIds.size() > 50) {
            throw new IllegalArgumentException("Maximal 50 Mitarbeiter-IDs erlaubt.");
        }
        Dienstleistung dl = dienstleistungRepository.findById(dienstleistungId)
                .orElseThrow(() -> new IllegalArgumentException("Dienstleistung nicht gefunden"));
        int dauer = dl.getDauerMinuten();
        int wochentag = datum.getDayOfWeek().getValue();
        String sessionId = session.getId();

        List<Verfuegbarkeit> alleVerfuegbarkeiten =
                verfuegbarkeitRepository.findByMitarbeiterIdIn(mitarbeiterIds);

        Map<Integer, List<Verfuegbarkeit>> verfByMitarbeiter = alleVerfuegbarkeiten.stream()
                .filter(v -> v.getWochentag().equals(wochentag))
                .collect(Collectors.groupingBy(v -> v.getMitarbeiter().getId()));

        List<Buchung> buchungen =
                buchungRepository.findByMitarbeiterIdsAndDatum(mitarbeiterIds, datum);

        Map<Integer, List<Buchung>> buchungenByMitarbeiter = buchungen.stream()
                .collect(Collectors.groupingBy(b -> b.getMitarbeiter().getId()));

        TreeSet<LocalTime> alleSlots = new TreeSet<>();
        for (List<Verfuegbarkeit> vList : verfByMitarbeiter.values()) {
            for (Verfuegbarkeit v : vList) {
                LocalTime t = v.getStartUhrzeit();
                while (!t.plusMinutes(dauer).isAfter(v.getEndUhrzeit())) {
                    alleSlots.add(t);
                    t = t.plusMinutes(dauer);
                }
            }
        }

        Map<LocalTime, Integer> slotMitarbeiter = new LinkedHashMap<>();
        for (LocalTime slotStart : alleSlots) {
            LocalTime slotEnd = slotStart.plusMinutes(dauer);
            for (Integer mid : mitarbeiterIds) {
                List<Verfuegbarkeit> vList = verfByMitarbeiter.getOrDefault(mid, List.of());
                boolean arbeitetHeute = vList.stream()
                        .anyMatch(v -> !slotStart.isBefore(v.getStartUhrzeit())
                                && !slotEnd.isAfter(v.getEndUhrzeit()));
                if (!arbeitetHeute) continue;

                List<Buchung> mBuchungen = buchungenByMitarbeiter.getOrDefault(mid, List.of());
                boolean belegt = mBuchungen.stream()
                        .anyMatch(b -> b.getStartUhrzeit().isBefore(slotEnd)
                                && b.getEndUhrzeit().isAfter(slotStart));
                if (belegt) continue;

                boolean gehalten = slotHoldService.isHeld(mid, datum, slotStart, sessionId);
                if (gehalten) continue;

                slotMitarbeiter.putIfAbsent(slotStart, mid);
                break;
            }
        }

        List<ZeitslotResponse> result = new ArrayList<>();
        for (LocalTime slotStart : alleSlots) {
            result.add(new ZeitslotResponse(
                    slotStart.toString(),
                    slotMitarbeiter.containsKey(slotStart),
                    slotMitarbeiter.getOrDefault(slotStart, -1)
            ));
        }
        return result;
    }

    /**
     * Hold für einen Slot anlegen.
     * POST /api/buchungen/slot-hold
     */
    @PostMapping("/slot-hold")
    @Operation(summary = "Slot reservieren", description = "Legt eine temporäre Reservierung (Hold) für einen Zeitslot an.")
    public ResponseEntity<Void> slotHold(
            HttpSession session,
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) Integer mitarbeiterId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datum,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startUhrzeit,
            @RequestParam(required = false) Integer dienstleistungId) {

        if (mitarbeiterId == null || datum == null || startUhrzeit == null || dienstleistungId == null) {
            slotHoldService.releaseAll(session.getId());
            return ResponseEntity.ok().build();
        }

        Dienstleistung dl = dienstleistungRepository.findById(dienstleistungId).orElse(null);
        if (dl == null) {
            return ResponseEntity.badRequest().build();
        }
        LocalTime endUhrzeit = startUhrzeit.plusMinutes(dl.getDauerMinuten());

        Long benutzerId = null;
        if (userDetails != null) {
            try {
                benutzerId = Long.parseLong(userDetails.getUsername());
            } catch (NumberFormatException ignored) {
                // username ist E-Mail, nicht numerisch – bleibt null
            }
        }

        slotHoldService.hold(session.getId(), benutzerId, mitarbeiterId, datum, startUhrzeit, endUhrzeit);
        return ResponseEntity.ok().build();
    }

    /**
     * Einen spezifischen Hold oder alle Holds der Session freigeben.
     * DELETE /api/buchungen/slot-hold
     */
    @DeleteMapping("/slot-hold")
    @Operation(summary = "Slot-Hold freigeben", description = "Gibt einen spezifischen Hold oder alle Holds der Session frei.")
    public ResponseEntity<Void> slotHoldRelease(
            HttpSession session,
            @RequestParam(required = false) Integer mitarbeiterId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datum,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startUhrzeit) {

        if (mitarbeiterId != null && datum != null && startUhrzeit != null) {
            slotHoldService.releaseOne(session.getId(), mitarbeiterId, datum, startUhrzeit);
        } else {
            slotHoldService.releaseAll(session.getId());
        }
        return ResponseEntity.ok().build();
    }

    /**
     * Alle Holds der Session freigeben – für navigator.sendBeacon() beim Page-Unload.
     * POST /api/buchungen/slot-hold-release
     */
    @PostMapping("/slot-hold-release")
    @Operation(summary = "Alle Slot-Holds freigeben", description = "Gibt alle Holds der aktuellen Session frei (für sendBeacon beim Page-Unload).")
    public ResponseEntity<Void> slotHoldReleaseAll(HttpSession session) {
        slotHoldService.releaseAll(session.getId());
        return ResponseEntity.ok().build();
    }
}
