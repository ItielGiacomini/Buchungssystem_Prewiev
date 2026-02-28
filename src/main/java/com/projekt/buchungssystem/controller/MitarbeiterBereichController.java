package com.projekt.buchungssystem.controller;

import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.service.BenutzerService;
import com.projekt.buchungssystem.service.BuchungService;
import com.projekt.buchungssystem.service.MitarbeiterService;
import com.projekt.buchungssystem.service.ZeiterfassungService;
import com.projekt.buchungssystem.repository.MitarbeiterRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;

@Controller
@RequestMapping("/mitarbeiter")
public class MitarbeiterBereichController {

    private final BenutzerService benutzerService;
    private final MitarbeiterRepository mitarbeiterRepository;
    private final BuchungService buchungService;
    private final MitarbeiterService mitarbeiterService;
    private final ZeiterfassungService zeiterfassungService;

    public MitarbeiterBereichController(BenutzerService benutzerService,
                                        MitarbeiterRepository mitarbeiterRepository,
                                        BuchungService buchungService,
                                        MitarbeiterService mitarbeiterService,
                                        ZeiterfassungService zeiterfassungService) {
        this.benutzerService = benutzerService;
        this.mitarbeiterRepository = mitarbeiterRepository;
        this.buchungService = buchungService;
        this.mitarbeiterService = mitarbeiterService;
        this.zeiterfassungService = zeiterfassungService;
    }

    private Mitarbeiter getMitarbeiterProfil(UserDetails userDetails) {
        Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalStateException("Benutzer nicht gefunden"));
        return mitarbeiterRepository.findByBenutzerAccount(benutzer)
            .orElseThrow(() -> new IllegalStateException("Kein Mitarbeiterprofil verknüpft"));
    }

    @GetMapping
    public String index() {
        return "redirect:/mitarbeiter/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("heuteBuchungen", buchungService.findByMitarbeiter(mitarbeiter.getId())
            .stream().filter(b -> b.getDatum().equals(LocalDate.now())).toList());
        model.addAttribute("offenerEintrag",
            zeiterfassungService.findOffenerEintrag(mitarbeiter).orElse(null));
        return "mitarbeiter/dashboard";
    }

    @GetMapping("/buchungen")
    public String buchungen(@AuthenticationPrincipal UserDetails userDetails,
                            @RequestParam(defaultValue = "kommend") String filter,
                            Model model) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        var alle = buchungService.findByMitarbeiter(mitarbeiter.getId());
        var gefiltert = switch (filter) {
            case "kommend" -> alle.stream()
                .filter(b -> !b.getDatum().isBefore(LocalDate.now()))
                .toList();
            case "vergangen" -> alle.stream()
                .filter(b -> b.getDatum().isBefore(LocalDate.now()))
                .toList();
            default -> alle;
        };
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("buchungen", gefiltert);
        model.addAttribute("filter", filter);
        return "mitarbeiter/buchungen";
    }

    @GetMapping("/zeiterfassung")
    public String zeiterfassung(@AuthenticationPrincipal UserDetails userDetails,
                                @RequestParam(defaultValue = "30") int tage,
                                Model model) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("offenerEintrag",
            zeiterfassungService.findOffenerEintrag(mitarbeiter).orElse(null));

        LocalDate bis = LocalDate.now();
        LocalDate von = bis.minusDays(tage);
        model.addAttribute("eintraege", zeiterfassungService.findZeitraum(mitarbeiter, von, bis));
        model.addAttribute("tage", tage);

        // Statistik
        LocalDate wocheStart = bis.with(java.time.DayOfWeek.MONDAY);
        LocalDate monatStart = bis.withDayOfMonth(1);
        long wMin = zeiterfassungService.nettoMinutenZeitraum(mitarbeiter, wocheStart, bis);
        long mMin = zeiterfassungService.nettoMinutenZeitraum(mitarbeiter, monatStart, bis);
        model.addAttribute("wocheStunden", String.format("%d:%02d h", wMin / 60, wMin % 60));
        model.addAttribute("monatStunden", String.format("%d:%02d h", mMin / 60, mMin % 60));
        return "mitarbeiter/zeiterfassung";
    }

    @PostMapping("/zeiterfassung/einstempeln")
    public String einstempeln(@AuthenticationPrincipal UserDetails userDetails,
                              RedirectAttributes redirectAttributes) {
        try {
            zeiterfassungService.einstempeln(getMitarbeiterProfil(userDetails));
            redirectAttributes.addFlashAttribute("erfolg", "Eingestempelt!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/mitarbeiter/zeiterfassung";
    }

    @PostMapping("/zeiterfassung/ausstempeln")
    public String ausstempeln(@AuthenticationPrincipal UserDetails userDetails,
                              RedirectAttributes redirectAttributes) {
        try {
            zeiterfassungService.ausstempeln(getMitarbeiterProfil(userDetails));
            redirectAttributes.addFlashAttribute("erfolg", "Ausgestempelt!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/mitarbeiter/zeiterfassung";
    }

    @PostMapping("/zeiterfassung/startzeit-korrigieren")
    public String startzeitKorrigieren(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam Long eintragsId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime neueStartzeit,
            RedirectAttributes redirectAttributes) {
        try {
            zeiterfassungService.startzeitKorrigieren(eintragsId, neueStartzeit);
            redirectAttributes.addFlashAttribute("erfolg", "Startzeit korrigiert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/mitarbeiter/zeiterfassung";
    }

    @PostMapping("/zeiterfassung/manuell")
    public String manuellErfassen(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datum,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startUhrzeit,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endUhrzeit,
            @RequestParam(defaultValue = "0") Integer pauseMinuten,
            @RequestParam(required = false) String notiz,
            RedirectAttributes redirectAttributes) {
        try {
            zeiterfassungService.manuellHinzufuegen(
                getMitarbeiterProfil(userDetails), datum, startUhrzeit, endUhrzeit, pauseMinuten, notiz);
            redirectAttributes.addFlashAttribute("erfolg", "Eintrag gespeichert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/mitarbeiter/zeiterfassung";
    }

    @GetMapping("/verfuegbarkeit")
    public String verfuegbarkeit(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("verfuegbarkeiten",
            mitarbeiterService.findVerfuegbarkeiten(mitarbeiter.getId()));
        return "mitarbeiter/verfuegbarkeit";
    }

    @PostMapping("/verfuegbarkeit/neu")
    public String verfuegbarkeitHinzufuegen(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam Integer wochentag,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startUhrzeit,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endUhrzeit,
            RedirectAttributes redirectAttributes) {
        try {
            Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
            mitarbeiterService.verfuegbarkeitHinzufuegen(
                mitarbeiter.getId(), wochentag, startUhrzeit, endUhrzeit);
            redirectAttributes.addFlashAttribute("erfolg", "Verfügbarkeit hinzugefügt!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/mitarbeiter/verfuegbarkeit";
    }

    @PostMapping("/verfuegbarkeit/{vid}/loeschen")
    public String verfuegbarkeitLoeschen(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer vid,
            RedirectAttributes redirectAttributes) {
        try {
            mitarbeiterService.verfuegbarkeitLoeschen(vid);
            redirectAttributes.addFlashAttribute("erfolg", "Verfügbarkeit gelöscht.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/mitarbeiter/verfuegbarkeit";
    }

    @GetMapping("/profil")
    public String profil(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername()).orElseThrow();
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("benutzer", benutzer);
        return "mitarbeiter/profil";
    }

    @PostMapping("/profil")
    public String profilSpeichern(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam String vorname,
            @RequestParam String nachname,
            @RequestParam(required = false) String telefon,
            RedirectAttributes redirectAttributes) {
        try {
            Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername()).orElseThrow();
            benutzerService.profilAktualisieren(benutzer.getId(), vorname, nachname, telefon);
            // Mitarbeiterprofil synchron halten
            Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
            mitarbeiter.setVorname(vorname);
            mitarbeiter.setNachname(nachname);
            mitarbeiter.setTelefon(telefon);
            mitarbeiterService.speichern(mitarbeiter);
            redirectAttributes.addFlashAttribute("erfolg", "Profil gespeichert.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/mitarbeiter/profil";
    }

    @GetMapping("/dienstleistungen")
    public String dienstleistungen(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("dienstleistungen", mitarbeiterService.findDienstleistungen(mitarbeiter.getId()));
        return "mitarbeiter/dienstleistungen";
    }

    @ExceptionHandler(IllegalStateException.class)
    public String handleKeinProfil(IllegalStateException ex, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("fehler",
            "Kein Mitarbeiterprofil verknüpft. Bitte einen Admin kontaktieren.");
        return "redirect:/dashboard";
    }

    @GetMapping("/zeiterfassung/export")
    public org.springframework.http.ResponseEntity<byte[]> zeiterfassungExport(
            @AuthenticationPrincipal UserDetails userDetails) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        java.util.List<com.projekt.buchungssystem.model.Zeiterfassung> eintraege =
            zeiterfassungService.findAlle(mitarbeiter);

        StringBuilder csv = new StringBuilder("\uFEFF"); // BOM für Excel-Kompatibilität
        csv.append("Datum,Von,Bis,Pause (Min.),Netto (h),Notiz,Manuell\n");

        for (com.projekt.buchungssystem.model.Zeiterfassung e : eintraege) {
            String netto = "";
            if (e.getEndUhrzeit() != null) {
                long min = java.time.Duration.between(e.getStartUhrzeit(), e.getEndUhrzeit())
                               .toMinutes() - e.getPauseMinuten();
                netto = min >= 0 ? String.format("%d:%02d", min / 60, min % 60) : "";
            }
            String notiz = e.getNotiz() != null
                ? "\"" + e.getNotiz().replace("\"", "\"\"") + "\"" : "";
            csv.append(e.getDatum()).append(",")
               .append(e.getStartUhrzeit()).append(",")
               .append(e.getEndUhrzeit() != null ? e.getEndUhrzeit() : "").append(",")
               .append(e.getPauseMinuten()).append(",")
               .append(netto).append(",")
               .append(notiz).append(",")
               .append(e.getManuellBearbeitet() ? "Ja" : "Nein").append("\n");
        }

        byte[] bytes = csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String filename = "zeiterfassung_" + mitarbeiter.getNachname()
            + "_" + java.time.LocalDate.now() + ".csv";

        return org.springframework.http.ResponseEntity.ok()
            .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
            .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .body(bytes);
    }
}
