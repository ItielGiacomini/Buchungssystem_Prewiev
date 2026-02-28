package com.projekt.buchungssystem.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.projekt.buchungssystem.service.BenutzerService;
import com.projekt.buchungssystem.service.EmailService;

@Controller
public class AuthController {

    private final BenutzerService benutzerService;

    public AuthController(BenutzerService benutzerService) {
        this.benutzerService = benutzerService;
    }

    @GetMapping("/")
    public String startseite() {
        return "index";
    }

    @GetMapping("/login")
    public String loginSeite() {
        return "auth/login";
    }

    @GetMapping("/registrieren")
    public String registrierungSeite() {
        return "auth/registrieren";
    }

    @GetMapping("/impressum")
    public String impressum() {
        return "impressum";
    }

    @GetMapping("/datenschutz")
    public String datenschutz() {
        return "datenschutz";
    }

    @GetMapping("/agb")
    public String agb() {
        return "agb";
    }

    @PostMapping("/registrieren")
    public String registrieren(
            @RequestParam String vorname,
            @RequestParam String nachname,
            @RequestParam String email,
            @RequestParam String passwort,
            @RequestParam(required = false) String telefon,
            @RequestParam(required = false) String datenschutzAkzeptiert,
            RedirectAttributes redirectAttributes) {

        if (datenschutzAkzeptiert == null) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte akzeptieren Sie die Datenschutzerklärung, um fortzufahren.");
            return "redirect:/registrieren";
        }

        try {
            benutzerService.registrieren(vorname, nachname, email, passwort, telefon);
            redirectAttributes.addFlashAttribute("erfolg", "Registrierung erfolgreich! Bitte einloggen.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/registrieren";
        }
    }
    @Autowired
private com.projekt.buchungssystem.repository.PasswortResetRepository passwortResetRepository;

@Autowired
private EmailService emailService;

@GetMapping("/passwort-vergessen")
public String passwortVergessenSeite() {
    return "auth/passwort-vergessen";
}

@PostMapping("/passwort-vergessen")
public String passwortVergessenSenden(@RequestParam String email, RedirectAttributes redirectAttributes) {
    benutzerService.passwortResetAnfordern(email, passwortResetRepository, emailService);
    redirectAttributes.addFlashAttribute("erfolg", "Falls die E-Mail existiert, wurde ein Reset-Link gesendet.");
    return "redirect:/passwort-vergessen";
}

@GetMapping("/passwort-reset")
public String passwortResetSeite(@RequestParam String token, Model model) {
    model.addAttribute("token", token);
    return "auth/passwort-reset";
}

@PostMapping("/passwort-reset")
public String passwortResetSpeichern(
        @RequestParam String token,
        @RequestParam String neuesPasswort,
        @RequestParam String neuesPasswortWiederholung,
        RedirectAttributes redirectAttributes) {

    if (!neuesPasswort.equals(neuesPasswortWiederholung)) {
        redirectAttributes.addFlashAttribute("fehler", "Passwörter stimmen nicht überein.");
        return "redirect:/passwort-reset?token=" + token;
    }

    boolean erfolg = benutzerService.passwortZuruecksetzen(token, neuesPasswort, passwortResetRepository);
    if (erfolg) {
        redirectAttributes.addFlashAttribute("erfolg", "Passwort erfolgreich geändert! Bitte einloggen.");
        return "redirect:/login";
    } else {
        redirectAttributes.addFlashAttribute("fehler", "Link ungültig oder abgelaufen.");
        return "redirect:/passwort-vergessen";
    }
}
}
