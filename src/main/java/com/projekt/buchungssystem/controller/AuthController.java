package com.projekt.buchungssystem.controller;

import com.projekt.buchungssystem.config.LoginRateLimitFilter;
import com.projekt.buchungssystem.config.RateLimitService;
import com.projekt.buchungssystem.dto.request.RegistrierungRequest;
import com.projekt.buchungssystem.service.BenutzerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final BenutzerService benutzerService;
    private final RateLimitService rateLimitService;

    public AuthController(BenutzerService benutzerService, RateLimitService rateLimitService) {
        this.benutzerService = benutzerService;
        this.rateLimitService = rateLimitService;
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
            @Valid RegistrierungRequest request,
            BindingResult bindingResult,
            @RequestParam(required = false) String datenschutzAkzeptiert,
            RedirectAttributes redirectAttributes) {

        if (datenschutzAkzeptiert == null) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte akzeptieren Sie die Datenschutzerklärung, um fortzufahren.");
            return "redirect:/registrieren";
        }

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte alle Pflichtfelder korrekt ausfüllen.");
            return "redirect:/registrieren";
        }

        try {
            benutzerService.registrieren(
                request.getVorname(), request.getNachname(),
                request.getEmail(), request.getPasswort(), request.getTelefon());
            redirectAttributes.addFlashAttribute("erfolg", "Registrierung erfolgreich! Bitte einloggen.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
            return "redirect:/registrieren";
        }
    }

    @GetMapping("/passwort-vergessen")
    public String passwortVergessenSeite() {
        return "auth/passwort-vergessen";
    }

    @PostMapping("/passwort-vergessen")
    public String passwortVergessenSenden(@RequestParam String email,
                                          HttpServletRequest request,
                                          RedirectAttributes redirectAttributes) {
        String ip = LoginRateLimitFilter.extractIp(request);
        if (!rateLimitService.resetBucket(ip).tryConsume(1)) {
            redirectAttributes.addFlashAttribute("fehler", "Zu viele Versuche. Bitte warte 10 Minuten.");
            return "redirect:/passwort-vergessen";
        }
        benutzerService.passwortResetAnfordern(email);
        redirectAttributes.addFlashAttribute("erfolg", "Falls die E-Mail existiert, wurde ein Reset-Link gesendet.");
        return "redirect:/passwort-vergessen";
    }

    @GetMapping("/passwort-reset")
    public String passwortResetSeite(
            @RequestParam(required = false) String token,
            Model model) {
        if (token != null) {
            model.addAttribute("token", token);
        }
        if (!model.containsAttribute("token") || model.getAttribute("token") == null) {
            return "redirect:/passwort-vergessen";
        }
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
            redirectAttributes.addFlashAttribute("token", token);
            return "redirect:/passwort-reset";
        }

        boolean erfolg = benutzerService.passwortZuruecksetzen(token, neuesPasswort);
        if (erfolg) {
            redirectAttributes.addFlashAttribute("erfolg", "Passwort erfolgreich geändert! Bitte einloggen.");
            return "redirect:/login";
        } else {
            redirectAttributes.addFlashAttribute("fehler", "Link ungültig oder abgelaufen.");
            return "redirect:/passwort-vergessen";
        }
    }
}
