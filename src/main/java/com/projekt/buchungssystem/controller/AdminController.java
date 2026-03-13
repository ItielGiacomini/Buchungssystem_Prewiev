package com.projekt.buchungssystem.controller;

import com.projekt.buchungssystem.dto.response.BenutzerResponse;
import com.projekt.buchungssystem.dto.response.BuchungListResponse;
import com.projekt.buchungssystem.dto.response.MitarbeiterResponse;
import com.projekt.buchungssystem.model.Buchung.BuchungStatus;
import com.projekt.buchungssystem.service.BenutzerService;
import com.projekt.buchungssystem.service.BuchungService;
import com.projekt.buchungssystem.service.DienstleistungService;
import com.projekt.buchungssystem.service.MitarbeiterService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final BuchungService buchungService;
    private final BenutzerService benutzerService;
    private final MitarbeiterService mitarbeiterService;
    private final DienstleistungService dienstleistungService;

    public AdminController(BuchungService buchungService,
                           BenutzerService benutzerService,
                           MitarbeiterService mitarbeiterService,
                           DienstleistungService dienstleistungService) {
        this.buchungService = buchungService;
        this.benutzerService = benutzerService;
        this.mitarbeiterService = mitarbeiterService;
        this.dienstleistungService = dienstleistungService;
    }

    private static final int PAGE_SIZE = 20;

    @GetMapping
    public String dashboard(
            @RequestParam(required = false) String statusFilter,
            @RequestParam(required = false) String suche,
            @RequestParam(required = false) Boolean alleZeiten,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        boolean zeigeAlle = Boolean.TRUE.equals(alleZeiten);
        LocalDate ladeAb = zeigeAlle ? null : LocalDate.now().minusDays(90);
        model.addAttribute("zeigeAlle", zeigeAlle);
        model.addAttribute("ladeAb", ladeAb);

        // Statistik-Kacheln immer gesamt (unabhängig vom Anzeigefilter) — via COUNT-Queries
        model.addAttribute("gesamtBuchungen", buchungService.countGesamt());
        model.addAttribute("ausstehend", buchungService.countByStatus(BuchungStatus.AUSSTEHEND));
        model.addAttribute("bestaetigt",  buchungService.countByStatus(BuchungStatus.BESTAETIGT));
        model.addAttribute("storniert",   buchungService.countByStatus(BuchungStatus.STORNIERT));
        model.addAttribute("aktiveMitarbeiter", mitarbeiterService.countAktive());
        model.addAttribute("aktiveBenutzer",    benutzerService.countAktive());

        // Paginierte + gefilterte Buchungen → Response-DTOs
        BuchungStatus status = null;
        if (statusFilter != null && !statusFilter.isBlank()) {
            try { status = BuchungStatus.valueOf(statusFilter); } catch (IllegalArgumentException ignored) {}
        }
        String sucheParam = (suche != null && !suche.isBlank()) ? suche.strip() : null;
        Page<com.projekt.buchungssystem.model.Buchung> buchungenPage = buchungService.alleMitDetailsFiltered(
            ladeAb, status, sucheParam, PageRequest.of(Math.max(0, page), PAGE_SIZE));

        List<BuchungListResponse> alleBuchungen = buchungenPage.getContent().stream()
            .map(BuchungListResponse::from)
            .toList();

        model.addAttribute("alleBuchungen", alleBuchungen);
        model.addAttribute("buchungenPage", buchungenPage);
        model.addAttribute("currentPage", buchungenPage.getNumber());
        model.addAttribute("statusFilter", statusFilter != null ? statusFilter : "");
        model.addAttribute("suche", suche != null ? suche : "");

        // Benutzer und Mitarbeiter als Response-DTOs
        model.addAttribute("alleBenutzer",
            benutzerService.alleBenutzer().stream().map(BenutzerResponse::from).toList());
        model.addAttribute("alleMitarbeiter",
            mitarbeiterService.alle().stream().map(MitarbeiterResponse::from).toList());
        model.addAttribute("alleDienstleistungen", dienstleistungService.alle());

        // --- Chart-Daten: letzte 6 Monate ---
        var chartBuchungen = buchungService.alleMitDetailsAb(LocalDate.now().minusMonths(6));
        var dtf = DateTimeFormatter.ofPattern("MMM yy", Locale.GERMAN);
        var now = LocalDate.now();

        var chartMonatLabels = new ArrayList<String>();
        var chartMonatDaten  = new ArrayList<Long>();
        for (int i = 5; i >= 0; i--) {
            LocalDate m = now.minusMonths(i);
            chartMonatLabels.add(m.format(dtf));
            chartMonatDaten.add(chartBuchungen.stream()
                .filter(b -> b.getDatum().getYear() == m.getYear()
                          && b.getDatum().getMonthValue() == m.getMonthValue())
                .count());
        }
        model.addAttribute("chartMonatLabels", chartMonatLabels);
        model.addAttribute("chartMonatDaten",  chartMonatDaten);

        // Status-Verteilung (letzte 6 Monate)
        model.addAttribute("chartStatusDaten", List.of(
            chartBuchungen.stream().filter(b -> b.getStatus() == BuchungStatus.AUSSTEHEND).count(),
            chartBuchungen.stream().filter(b -> b.getStatus() == BuchungStatus.BESTAETIGT).count(),
            chartBuchungen.stream().filter(b -> b.getStatus() == BuchungStatus.ABGESCHLOSSEN).count(),
            chartBuchungen.stream().filter(b -> b.getStatus() == BuchungStatus.STORNIERT).count(),
            chartBuchungen.stream().filter(b -> b.getStatus() == BuchungStatus.AUSGEFALLEN).count()
        ));

        // Top-5 Mitarbeiter nach Buchungsanzahl (letzte 6 Monate)
        var maStats = chartBuchungen.stream()
            .collect(Collectors.groupingBy(
                b -> b.getMitarbeiter().getVorname() + " " + b.getMitarbeiter().getNachname(),
                Collectors.counting()))
            .entrySet().stream()
            .sorted(java.util.Map.Entry.<String, Long>comparingByValue().reversed())
            .limit(5)
            .toList();
        model.addAttribute("chartMaLabels", maStats.stream().map(java.util.Map.Entry::getKey).toList());
        model.addAttribute("chartMaDaten",  maStats.stream().map(java.util.Map.Entry::getValue).toList());

        return "admin/dashboard";
    }
}
