package com.projekt.buchungssystem.controller;

import com.projekt.buchungssystem.dto.request.PasswortAenderungRequest;
import com.projekt.buchungssystem.dto.request.ProfilUpdateRequest;
import com.projekt.buchungssystem.dto.response.BuchungListResponse;
import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Buchung.BuchungStatus;
import com.projekt.buchungssystem.service.BenutzerService;
import com.projekt.buchungssystem.service.BuchungService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/kunden")
public class DashboardController {

    private final BenutzerService benutzerService;
    private final BuchungService buchungService;

    public DashboardController(BenutzerService benutzerService, BuchungService buchungService) {
        this.benutzerService = benutzerService;
        this.buchungService = buchungService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Benutzer benutzer = getBenutzer(userDetails);
        List<Buchung> buchungenEntities = buchungService.findByBenutzerMitDetails(benutzer.getId());

        // Stats aus Entity-Liste berechnen (kein DB-Trip nötig)
        long statAusstehend = buchungenEntities.stream().filter(b -> b.getStatus() == BuchungStatus.AUSSTEHEND).count();
        long statBestaetigt = buchungenEntities.stream().filter(b -> b.getStatus() == BuchungStatus.BESTAETIGT).count();
        long statGeplant     = statAusstehend + statBestaetigt;

        // Nächster bevorstehender Termin (noch als Entity für Datum-Extraktion)
        LocalDate heute = LocalDate.now();
        Buchung naechste = buchungenEntities.stream()
            .filter(b -> !b.getDatum().isBefore(heute)
                      && b.getStatus() != BuchungStatus.STORNIERT
                      && b.getStatus() != BuchungStatus.ABGESCHLOSSEN
                      && b.getStatus() != BuchungStatus.AUSGEFALLEN)
            .min(Comparator.comparing(Buchung::getDatum).thenComparing(Buchung::getStartUhrzeit))
            .orElse(null);

        // Entities → Response-DTOs
        List<BuchungListResponse> buchungen = buchungenEntities.stream()
            .map(BuchungListResponse::from)
            .toList();

        model.addAttribute("benutzer", benutzer);
        model.addAttribute("buchungen", buchungen);

        // Begrüßung nach Tageszeit
        int hour = LocalTime.now().getHour();
        String begruessung = hour < 12 ? "Guten Morgen" : hour < 18 ? "Guten Tag" : "Guten Abend";
        model.addAttribute("begruessung", begruessung);

        model.addAttribute("statGeplant",    statGeplant);
        model.addAttribute("statAusstehend", statAusstehend);
        model.addAttribute("statBestaetigt", statBestaetigt);

        if (naechste != null) {
            model.addAttribute("naechsteBuchung", BuchungListResponse.from(naechste));
            model.addAttribute("naechsteTag",   naechste.getDatum().format(DateTimeFormatter.ofPattern("dd")));
            model.addAttribute("naechsteMonat", naechste.getDatum().format(DateTimeFormatter.ofPattern("MMM", Locale.GERMAN)));
            model.addAttribute("naechsteJahr",  naechste.getDatum().format(DateTimeFormatter.ofPattern("yyyy")));
        }

        return "dashboard";
    }

    @GetMapping("/profil/passwort")
    public String passwortAendernSeite() {
        return "profil/passwort";
    }

    @PostMapping("/profil/passwort")
    public String passwortAendern(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid PasswortAenderungRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte alle Felder ausfüllen.");
            return "redirect:/kunden/profil/passwort";
        }
        if (!request.getNeuesPasswort().equals(request.getNeuesPasswortWiederholung())) {
            redirectAttributes.addFlashAttribute("fehler", "Die neuen Passwörter stimmen nicht überein.");
            return "redirect:/kunden/profil/passwort";
        }
        try {
            benutzerService.passwortAendern(getBenutzer(userDetails).getId(),
                request.getAltesPasswort(), request.getNeuesPasswort());
            redirectAttributes.addFlashAttribute("erfolg", "Passwort erfolgreich geändert!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/kunden/profil/passwort";
    }

    @GetMapping("/profil")
    public String profilSeite(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        model.addAttribute("benutzer", getBenutzer(userDetails));
        return "profil/index";
    }

    @PostMapping("/profil")
    public String profilSpeichern(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid ProfilUpdateRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte Vor- und Nachname angeben.");
            return "redirect:/kunden/profil";
        }
        try {
            benutzerService.profilAktualisieren(getBenutzer(userDetails).getId(),
                request.getVorname(), request.getNachname(), request.getTelefon());
            redirectAttributes.addFlashAttribute("erfolg", "Profil erfolgreich aktualisiert!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/kunden/profil";
    }

    @PostMapping("/profil/konto-loeschen")
    public String kontoLoeschen(
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            benutzerService.kontoLoeschen(getBenutzer(userDetails).getId());
            request.getSession().invalidate();
            return "redirect:/?kontoGeloescht=true";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", "Konto konnte nicht gelöscht werden: " + e.getMessage());
            return "redirect:/kunden/profil";
        }
    }

    private Benutzer getBenutzer(UserDetails userDetails) {
        return benutzerService.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));
    }
}
