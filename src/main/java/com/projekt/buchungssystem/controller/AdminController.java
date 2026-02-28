package com.projekt.buchungssystem.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.projekt.buchungssystem.model.Buchung.BuchungStatus;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.service.BenutzerService;
import com.projekt.buchungssystem.service.BuchungService;
import com.projekt.buchungssystem.service.DienstleistungService;
import com.projekt.buchungssystem.service.MitarbeiterService;
import com.projekt.buchungssystem.service.ZeiterfassungService;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Value("${app.admin.pin}")
    private String adminPin;

    private final BuchungService buchungService;
    private final BenutzerService benutzerService;
    private final MitarbeiterService mitarbeiterService;
    private final DienstleistungService dienstleistungService;
    private final ZeiterfassungService zeiterfassungService;

    public AdminController(BuchungService buchungService,
                           BenutzerService benutzerService,
                           MitarbeiterService mitarbeiterService,
                           DienstleistungService dienstleistungService,
                           ZeiterfassungService zeiterfassungService) {
        this.buchungService = buchungService;
        this.benutzerService = benutzerService;
        this.mitarbeiterService = mitarbeiterService;
        this.dienstleistungService = dienstleistungService;
        this.zeiterfassungService = zeiterfassungService;
    }

    @GetMapping
    public String dashboard(
            @RequestParam(required = false) String statusFilter,
            @RequestParam(required = false) String suche,
            Model model) {

        var alleBuchungen = buchungService.alle();

        // Statistiken (immer über alle)
        model.addAttribute("gesamtBuchungen", alleBuchungen.size());
        model.addAttribute("ausstehend",  alleBuchungen.stream().filter(b -> b.getStatus().name().equals("AUSSTEHEND")).count());
        model.addAttribute("bestaetigt",  alleBuchungen.stream().filter(b -> b.getStatus().name().equals("BESTAETIGT")).count());
        model.addAttribute("storniert",   alleBuchungen.stream().filter(b -> b.getStatus().name().equals("STORNIERT")).count());
        model.addAttribute("aktiveMitarbeiter", mitarbeiterService.alle().stream().filter(m -> m.getAktiv()).count());
        model.addAttribute("aktiveBenutzer", benutzerService.alleBenutzer().stream().filter(b -> b.getAktiv()).count());

        // Gefilterte Buchungen
        var gefiltert = alleBuchungen.stream();
        if (statusFilter != null && !statusFilter.isBlank()) {
            gefiltert = gefiltert.filter(b -> b.getStatus().name().equals(statusFilter));
        }
        if (suche != null && !suche.isBlank()) {
            String q = suche.toLowerCase();
            gefiltert = gefiltert.filter(b ->
                (b.getBenutzer().getVorname() + " " + b.getBenutzer().getNachname()).toLowerCase().contains(q)
                || b.getBenutzer().getEmail().toLowerCase().contains(q)
                || b.getDienstleistung().getName().toLowerCase().contains(q)
                || (b.getMitarbeiter().getVorname() + " " + b.getMitarbeiter().getNachname()).toLowerCase().contains(q)
            );
        }

        model.addAttribute("alleBuchungen", gefiltert.toList());
        model.addAttribute("statusFilter", statusFilter != null ? statusFilter : "");
        model.addAttribute("suche", suche != null ? suche : "");
        model.addAttribute("alleBenutzer", benutzerService.alleBenutzer());
        model.addAttribute("alleMitarbeiter", mitarbeiterService.alle());
        model.addAttribute("alleDienstleistungen", dienstleistungService.alle());
        return "admin/dashboard";
    }

    // --- Buchungen ---

    @PostMapping("/buchungen/{id}/status")
    public String statusAendern(
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String kommentar,
            RedirectAttributes redirectAttributes) {
        try {
            buchungService.statusAendern(id, BuchungStatus.valueOf(status), null, kommentar);
            redirectAttributes.addFlashAttribute("erfolg", "Status erfolgreich geändert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin";
    }

    // --- Benutzer ---

    @PostMapping("/benutzer/{id}/deaktivieren")
    public String benutzerDeaktivieren(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            benutzerService.deaktivieren(id);
            redirectAttributes.addFlashAttribute("erfolg", "Benutzer deaktiviert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin";
    }

    // --- Mitarbeiter ---

    @GetMapping("/mitarbeiter/{id}/einstellungen")
    public String mitarbeiterEinstellungen(@PathVariable Integer id, Model model) {
        Mitarbeiter mitarbeiter = mitarbeiterService.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("verfuegbarkeiten", mitarbeiterService.findVerfuegbarkeiten(id));
        model.addAttribute("eintraege", zeiterfassungService.findAlle(mitarbeiter));
        return "admin/mitarbeiter-einstellungen";
    }

    @GetMapping("/mitarbeiter/neu")
    public String mitarbeiterNeuSeite(Model model) {
        model.addAttribute("mitarbeiter", new Mitarbeiter());
        return "admin/mitarbeiter-formular";
    }

    @PostMapping("/mitarbeiter/neu")
    public String mitarbeiterErstellen(
            @RequestParam String vorname,
            @RequestParam String nachname,
            @RequestParam String email,
            @RequestParam(required = false) String telefon,
            @RequestParam(required = false) Mitarbeiter.Beschaeftigung beschaeftigung,
            RedirectAttributes redirectAttributes) {
        try {
            mitarbeiterService.erstellen(vorname, nachname, email, telefon, beschaeftigung);
            redirectAttributes.addFlashAttribute("erfolg", "Mitarbeiter erfolgreich angelegt!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin";
    }

    @GetMapping("/mitarbeiter/{id}/bearbeiten")
    public String mitarbeiterBearbeitenSeite(@PathVariable Integer id, Model model) {
        Mitarbeiter mitarbeiter = mitarbeiterService.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        model.addAttribute("mitarbeiter", mitarbeiter);
        return "admin/mitarbeiter-formular";
    }

    @PostMapping("/mitarbeiter/{id}/aktualisieren")
    public String mitarbeiterAktualisieren(
            @PathVariable Integer id,
            @RequestParam String vorname,
            @RequestParam String nachname,
            @RequestParam String email,
            @RequestParam(required = false) String telefon,
            @RequestParam(required = false) Mitarbeiter.Beschaeftigung beschaeftigung,
            RedirectAttributes redirectAttributes) {
        try {
            mitarbeiterService.aktualisieren(id, vorname, nachname, email, telefon, beschaeftigung);
            redirectAttributes.addFlashAttribute("erfolg", "Mitarbeiter erfolgreich aktualisiert!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + id + "/einstellungen";
    }

    @PostMapping("/mitarbeiter/{id}/account-anlegen")
    public String mitarbeiterAccountAnlegen(
            @PathVariable Integer id,
            @RequestParam String email,
            @RequestParam String passwort,
            RedirectAttributes redirectAttributes) {
        try {
            benutzerService.mitarbeiterAccountErstellen(id, email, passwort);
            redirectAttributes.addFlashAttribute("erfolg", "Mitarbeiter-Account erfolgreich angelegt!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + id + "/einstellungen";
    }

    @PostMapping("/mitarbeiter/{id}/account-loeschen")
    public String mitarbeiterAccountLoeschen(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            benutzerService.mitarbeiterAccountLoeschen(id);
            redirectAttributes.addFlashAttribute("erfolg", "Login-Account gelöscht.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + id + "/einstellungen";
    }

    @PostMapping("/mitarbeiter/{id}/deaktivieren")
    public String mitarbeiterDeaktivieren(@PathVariable Integer id,
                                          @RequestParam String pin,
                                          RedirectAttributes redirectAttributes) {
        if (!adminPin.equals(pin)) {
            redirectAttributes.addFlashAttribute("fehler", "Falscher PIN. Aktion abgebrochen.");
            return "redirect:/admin/mitarbeiter/" + id + "/einstellungen";
        }
        try {
            mitarbeiterService.deaktivieren(id);
            redirectAttributes.addFlashAttribute("erfolg", "Mitarbeiter deaktiviert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + id + "/einstellungen";
    }

    @PostMapping("/mitarbeiter/{id}/aktivieren")
    public String mitarbeiterAktivieren(@PathVariable Integer id,
                                        @RequestParam String pin,
                                        RedirectAttributes redirectAttributes) {
        if (!adminPin.equals(pin)) {
            redirectAttributes.addFlashAttribute("fehler", "Falscher PIN. Aktion abgebrochen.");
            return "redirect:/admin/mitarbeiter/" + id + "/einstellungen";
        }
        try {
            mitarbeiterService.aktivieren(id);
            redirectAttributes.addFlashAttribute("erfolg", "Mitarbeiter wieder aktiviert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + id + "/einstellungen";
    }
    // --- Dienstleistungen ---

    @GetMapping("/dienstleistungen/neu")
    public String dienstleistungNeuSeite(Model model) {
        model.addAttribute("dienstleistung", new com.projekt.buchungssystem.model.Dienstleistung());
        return "admin/dienstleistung-formular";
    }

    @PostMapping("/dienstleistungen/neu")
    public String dienstleistungErstellen(
            @RequestParam String name,
            @RequestParam(required = false) String beschreibung,
            @RequestParam Integer dauerMinuten,
            @RequestParam java.math.BigDecimal preis,
            RedirectAttributes redirectAttributes) {
        try {
            dienstleistungService.erstellen(name, beschreibung, dauerMinuten, preis);
            redirectAttributes.addFlashAttribute("erfolg", "Dienstleistung erfolgreich angelegt!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin";
    }

    @GetMapping("/dienstleistungen/{id}/bearbeiten")
    public String dienstleistungBearbeitenSeite(@PathVariable Integer id, Model model) {
        com.projekt.buchungssystem.model.Dienstleistung d = dienstleistungService.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Dienstleistung nicht gefunden"));
        model.addAttribute("dienstleistung", d);
        return "admin/dienstleistung-formular";
    }

    @PostMapping("/dienstleistungen/{id}/aktualisieren")
    public String dienstleistungAktualisieren(
            @PathVariable Integer id,
            @RequestParam String name,
            @RequestParam(required = false) String beschreibung,
            @RequestParam Integer dauerMinuten,
            @RequestParam java.math.BigDecimal preis,
            RedirectAttributes redirectAttributes) {
        try {
            dienstleistungService.aktualisieren(id, name, beschreibung, dauerMinuten, preis);
            redirectAttributes.addFlashAttribute("erfolg", "Dienstleistung erfolgreich aktualisiert!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin";
    }
    // --- Zeiterfassung ---

    @GetMapping("/mitarbeiter/{id}/zeiterfassung")
    public String zeiterfassungUebersicht(@PathVariable Integer id, Model model) {
        Mitarbeiter mitarbeiter = mitarbeiterService.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("eintraege", zeiterfassungService.findAlle(mitarbeiter));
        return "admin/zeiterfassung-uebersicht";
    }

    @GetMapping("/zeiterfassung/{eid}/bearbeiten")
    public String zeiterfassungBearbeitenSeite(
            @PathVariable Long eid,
            @RequestParam Integer mitarbeiterId,
            Model model) {
        model.addAttribute("eintrag", zeiterfassungService.findById(eid)
            .orElseThrow(() -> new IllegalArgumentException("Eintrag nicht gefunden")));
        model.addAttribute("mitarbeiterId", mitarbeiterId);
        return "admin/zeiterfassung-bearbeiten";
    }

    @PostMapping("/zeiterfassung/{eid}/loeschen")
    public String zeiterfassungLoeschen(
            @PathVariable Long eid,
            @RequestParam Integer mitarbeiterId,
            RedirectAttributes redirectAttributes) {
        try {
            zeiterfassungService.loeschen(eid);
            redirectAttributes.addFlashAttribute("erfolg", "Eintrag gelöscht.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + mitarbeiterId + "/einstellungen";
    }

    @PostMapping("/zeiterfassung/{eid}/bearbeiten")
    public String zeiterfassungBearbeiten(
            @PathVariable Long eid,
            @RequestParam Integer mitarbeiterId,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate datum,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.TIME) java.time.LocalTime startUhrzeit,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.TIME) java.time.LocalTime endUhrzeit,
            @RequestParam(defaultValue = "0") Integer pauseMinuten,
            @RequestParam(required = false) String notiz,
            RedirectAttributes redirectAttributes) {
        try {
            zeiterfassungService.aktualisieren(eid, datum, startUhrzeit, endUhrzeit, pauseMinuten, notiz);
            redirectAttributes.addFlashAttribute("erfolg", "Eintrag gespeichert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + mitarbeiterId + "/einstellungen";
    }

    // --- Verfügbarkeiten ---

    @GetMapping("/mitarbeiter/{id}/verfuegbarkeit")
    public String verfuegbarkeitSeite(@PathVariable Integer id, Model model) {
        Mitarbeiter mitarbeiter = mitarbeiterService.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Mitarbeiter nicht gefunden"));
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("verfuegbarkeiten", mitarbeiterService.findVerfuegbarkeiten(id));
        return "admin/verfuegbarkeit";
    }

    @PostMapping("/mitarbeiter/{id}/verfuegbarkeit/neu")
    public String verfuegbarkeitHinzufuegen(
            @PathVariable Integer id,
            @RequestParam Integer wochentag,
            @RequestParam java.time.LocalTime startUhrzeit,
            @RequestParam java.time.LocalTime endUhrzeit,
            RedirectAttributes redirectAttributes) {
        try {
            mitarbeiterService.verfuegbarkeitHinzufuegen(id, wochentag, startUhrzeit, endUhrzeit);
            redirectAttributes.addFlashAttribute("erfolg", "Verfügbarkeit hinzugefügt!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + id + "/einstellungen";
    }

    @PostMapping("/mitarbeiter/{mid}/verfuegbarkeit/{vid}/loeschen")
    public String verfuegbarkeitLoeschen(
            @PathVariable Integer mid,
            @PathVariable Integer vid,
            RedirectAttributes redirectAttributes) {
        try {
            mitarbeiterService.verfuegbarkeitLoeschen(vid);
            redirectAttributes.addFlashAttribute("erfolg", "Verfügbarkeit gelöscht!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/admin/mitarbeiter/" + mid + "/einstellungen";
    }       
}