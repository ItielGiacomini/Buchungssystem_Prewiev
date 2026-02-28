package com.projekt.buchungssystem.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.service.BenutzerService;
import com.projekt.buchungssystem.service.BuchungService;


@Controller
public class DashboardController {

    private final BenutzerService benutzerService;
    private final BuchungService buchungService;

    public DashboardController(BenutzerService benutzerService, BuchungService buchungService) {
        this.benutzerService = benutzerService;
        this.buchungService = buchungService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));

        model.addAttribute("benutzer", benutzer);
        model.addAttribute("buchungen", buchungService.findByBenutzer(benutzer.getId()));

        return "dashboard";
    }
    @GetMapping("/profil/passwort")
    public String passwortAendernSeite() {
        return "profil/passwort";
    }

@PostMapping("/profil/passwort")
public String passwortAendern(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestParam String altesPasswort,
        @RequestParam String neuesPasswort,
        @RequestParam String neuesPasswortWiederholung,
        RedirectAttributes redirectAttributes) {

    if (!neuesPasswort.equals(neuesPasswortWiederholung)) {
        redirectAttributes.addFlashAttribute("fehler", "Die neuen Passwörter stimmen nicht überein.");
        return "redirect:/profil/passwort";
    }

    try {
        Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));
        benutzerService.passwortAendern(benutzer.getId(), altesPasswort, neuesPasswort);
        redirectAttributes.addFlashAttribute("erfolg", "Passwort erfolgreich geändert!");
        return "redirect:/profil/passwort";
    } catch (IllegalArgumentException e) {
        redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        return "redirect:/profil/passwort";
    }
    }
    @GetMapping("/profil")
    public String profilSeite(@AuthenticationPrincipal UserDetails userDetails, Model model) {
    Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
        .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));
    model.addAttribute("benutzer", benutzer);
    return "profil/index";
}

@PostMapping("/profil")
public String profilSpeichern(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestParam String vorname,
        @RequestParam String nachname,
        @RequestParam(required = false) String telefon,
        RedirectAttributes redirectAttributes) {

    try {
        Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));
        benutzerService.profilAktualisieren(benutzer.getId(), vorname, nachname, telefon);
        redirectAttributes.addFlashAttribute("erfolg", "Profil erfolgreich aktualisiert!");
    } catch (Exception e) {
        redirectAttributes.addFlashAttribute("fehler", e.getMessage());
    }
    return "redirect:/profil";
}

@PostMapping("/profil/konto-loeschen")
public String kontoLoeschen(
        @AuthenticationPrincipal UserDetails userDetails,
        HttpServletRequest request,
        RedirectAttributes redirectAttributes) {
    try {
        Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));
        benutzerService.kontoLoeschen(benutzer.getId());
        request.getSession().invalidate();
        return "redirect:/?kontoGeloescht=true";
    } catch (Exception e) {
        redirectAttributes.addFlashAttribute("fehler", "Konto konnte nicht gelöscht werden: " + e.getMessage());
        return "redirect:/profil";
    }
}
}
