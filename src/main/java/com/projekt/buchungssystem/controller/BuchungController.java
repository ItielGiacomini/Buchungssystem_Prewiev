package com.projekt.buchungssystem.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.projekt.buchungssystem.dto.request.BuchungCreateRequest;
import com.projekt.buchungssystem.dto.request.BuchungUmbuchenRequest;
import com.projekt.buchungssystem.dto.response.BuchungDetailResponse;
import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Dienstleistung;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.service.BenutzerService;
import com.projekt.buchungssystem.service.BuchungService;
import com.projekt.buchungssystem.service.DienstleistungService;
import com.projekt.buchungssystem.service.MitarbeiterService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/kunden/buchungen")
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
            @Valid BuchungCreateRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte alle Pflichtfelder ausfüllen.");
            return "redirect:/kunden/buchungen/neu";
        }

        try {
            if (request.getDatum().isBefore(LocalDate.now())) {
                redirectAttributes.addFlashAttribute("fehler", "Das Buchungsdatum darf nicht in der Vergangenheit liegen.");
                return "redirect:/kunden/buchungen/neu";
            }

            Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));

            buchungService.erstellen(
                benutzer.getId(), request.getMitarbeiterId(), request.getDienstleistungId(),
                request.getDatum(), request.getStartUhrzeit(), request.getNotizen()
            );

            redirectAttributes.addFlashAttribute("erfolg", "Buchung erfolgreich erstellt!");
            return "redirect:/kunden/dashboard";

        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/kunden/buchungen/neu";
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

            Buchung buchung = buchungService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Buchung nicht gefunden"));

            if (!buchung.getBenutzer().getId().equals(benutzer.getId())) {
                redirectAttributes.addFlashAttribute("fehler", "Zugriff verweigert: Sie können nur Ihre eigenen Buchungen stornieren.");
                return "redirect:/kunden/dashboard";
            }

            buchungService.stornieren(id, benutzer.getId());
            redirectAttributes.addFlashAttribute("erfolg", "Buchung wurde storniert.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/kunden/dashboard";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }

        return "redirect:/kunden/dashboard";
    }

    @GetMapping("/zeitslots")
    public String zeitslots(
            @RequestParam Integer mitarbeiterId,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate datum,
            @RequestParam Integer dienstleistungId,
            Model model) {

        model.addAttribute("mitarbeiterId", mitarbeiterId);
        model.addAttribute("datum", datum);
        model.addAttribute("dienstleistungId", dienstleistungId);
        model.addAttribute("buchungen", buchungService.findByMitarbeiterAmDatum(mitarbeiterId, datum));

        return "buchung/zeitslots :: zeitslotListe";
    }

    @GetMapping("/{id}/bearbeiten")
    public String buchungBearbeitenFormular(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));

            Buchung buchung = buchungService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Buchung nicht gefunden"));

            if (!buchung.getBenutzer().getId().equals(benutzer.getId())) {
                redirectAttributes.addFlashAttribute("fehler", "Zugriff verweigert.");
                return "redirect:/kunden/dashboard";
            }

            if (buchung.getStatus() != Buchung.BuchungStatus.AUSSTEHEND) {
                redirectAttributes.addFlashAttribute("fehler", "Nur ausstehende Buchungen können bearbeitet werden.");
                return "redirect:/kunden/buchungen/" + id;
            }

            List<Mitarbeiter> mitarbeiter = mitarbeiterService.alleAktiven().stream()
                .filter(m -> m.getDienstleistungen().stream()
                    .anyMatch(dl -> dl.getId().equals(buchung.getDienstleistung().getId())))
                .collect(Collectors.toList());

            model.addAttribute("buchung", buchung);
            model.addAttribute("mitarbeiter", mitarbeiter);

            Map<Integer, List<Integer>> mdMap = mitarbeiter.stream().collect(Collectors.toMap(
                Mitarbeiter::getId,
                m -> m.getDienstleistungen().stream()
                      .map(Dienstleistung::getId)
                      .collect(Collectors.toList())
            ));
            model.addAttribute("mitarbeiterDienstleistungenJson",
                new ObjectMapper().writeValueAsString(mdMap));

            return "buchung/bearbeiten";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/kunden/dashboard";
        }
    }

    @PostMapping("/{id}/bearbeiten")
    public String buchungUmbuchen(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid BuchungUmbuchenRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte alle Felder ausfüllen.");
            return "redirect:/kunden/buchungen/" + id + "/bearbeiten";
        }

        try {
            Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));

            buchungService.umbuchen(id, benutzer.getId(),
                request.getMitarbeiterId(), request.getDatum(), request.getStartUhrzeit());

            redirectAttributes.addFlashAttribute("erfolg", "Termin wurde erfolgreich umgebucht!");
            return "redirect:/kunden/dashboard";

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/kunden/buchungen/" + id + "/bearbeiten";
        }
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

            if (!buchung.getBenutzer().getId().equals(benutzer.getId())) {
                redirectAttributes.addFlashAttribute("fehler", "Zugriff verweigert.");
                return "redirect:/kunden/dashboard";
            }

            var logs = buchungService.findLogsByBuchung(buchung.getId());
            model.addAttribute("buchung", BuchungDetailResponse.from(buchung, logs));
            return "buchung/detail";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/kunden/dashboard";
        }
    }
}
