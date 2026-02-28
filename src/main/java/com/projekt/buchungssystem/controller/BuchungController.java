package com.projekt.buchungssystem.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Dienstleistung;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.service.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/buchungen")
public class BuchungController {

    private final BuchungService buchungService;
    private final BenutzerService benutzerService;
    private final DienstleistungService dienstleistungService;
    private final MitarbeiterService mitarbeiterService;

    public BuchungController(BuchungService buchungService,
                             BenutzerService benutzerService,
                             DienstleistungService dienstleistungService,
                             MitarbeiterService mitarbeiterService) {
        this.buchungService = buchungService;
        this.benutzerService = benutzerService;
        this.dienstleistungService = dienstleistungService;
        this.mitarbeiterService = mitarbeiterService;
    }

    @GetMapping("/neu")
    public String neueBuchungFormular(Model model) throws Exception {
        List<Mitarbeiter> mitarbeiter = mitarbeiterService.alleAktiven();
        model.addAttribute("dienstleistungen", dienstleistungService.alleAktiven());
        model.addAttribute("mitarbeiter", mitarbeiter);
        Map<Integer, List<Integer>> mdMap = mitarbeiter.stream().collect(Collectors.toMap(
            Mitarbeiter::getId,
            m -> m.getDienstleistungen().stream()
                  .map(Dienstleistung::getId)
                  .collect(Collectors.toList())
        ));
        model.addAttribute("mitarbeiterDienstleistungenJson",
            new ObjectMapper().writeValueAsString(mdMap));
        return "buchung/formular";
    }

    @PostMapping("/neu")
    public String buchungErstellen(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam Integer mitarbeiterId,
            @RequestParam Integer dienstleistungId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datum,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startUhrzeit,
            @RequestParam(required = false) String notizen,
            RedirectAttributes redirectAttributes) {

        try {
            Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));

            buchungService.erstellen(
                benutzer.getId(), mitarbeiterId, dienstleistungId,
                datum, startUhrzeit, notizen
            );

            redirectAttributes.addFlashAttribute("erfolg", "Buchung erfolgreich erstellt!");
            return "redirect:/dashboard";

        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/buchungen/neu";
        }
    }

    @PostMapping("/{id}/stornieren")
    public String stornieren(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        try {
            Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));

            buchungService.stornieren(id, benutzer.getId());
            redirectAttributes.addFlashAttribute("erfolg", "Buchung wurde storniert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }

        return "redirect:/dashboard";
    }

    @GetMapping("/zeitslots")
    public String zeitslots(
            @RequestParam Integer mitarbeiterId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datum,
            @RequestParam Integer dienstleistungId,
            Model model) {

        model.addAttribute("mitarbeiterId", mitarbeiterId);
        model.addAttribute("datum", datum);
        model.addAttribute("dienstleistungId", dienstleistungId);
        model.addAttribute("buchungen", buchungService.findByMitarbeiter(mitarbeiterId));

        return "buchung/zeitslots :: zeitslotListe";
    }
    @GetMapping("/{id}")
    public String buchungDetail(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails,
        Model model,
        RedirectAttributes redirectAttributes) {

    try {
        Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));

        Buchung buchung = buchungService.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Buchung nicht gefunden"));

        // Sicherheitscheck – nur eigene Buchungen
        if (!buchung.getBenutzer().getId().equals(benutzer.getId())) {
            redirectAttributes.addFlashAttribute("fehler", "Zugriff verweigert.");
            return "redirect:/dashboard";
        }

        model.addAttribute("buchung", buchung);
        model.addAttribute("logs", buchungService.findLogsByBuchung(buchung.getId()));
        return "buchung/detail";

    } catch (IllegalArgumentException e) {
        redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        return "redirect:/dashboard";
    }
    }
}
