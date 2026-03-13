package com.projekt.buchungssystem.controller;

import com.projekt.buchungssystem.dto.request.ProfilUpdateRequest;
import com.projekt.buchungssystem.dto.request.VerfuegbarkeitRequest;
import com.projekt.buchungssystem.dto.request.ZeiterfassungRequest;
import com.projekt.buchungssystem.dto.response.BuchungListResponse;
import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Buchung;
import com.projekt.buchungssystem.model.Buchung.BuchungStatus;
import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.service.BenutzerService;
import com.projekt.buchungssystem.service.BuchungService;
import com.projekt.buchungssystem.service.MitarbeiterService;
import com.projekt.buchungssystem.service.ZeiterfassungService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/mitarbeiter")
public class MitarbeiterBereichController {

    private static final Logger log = LoggerFactory.getLogger(MitarbeiterBereichController.class);

    private final BenutzerService benutzerService;
    private final BuchungService buchungService;
    private final MitarbeiterService mitarbeiterService;
    private final ZeiterfassungService zeiterfassungService;

    public MitarbeiterBereichController(BenutzerService benutzerService,
                                        BuchungService buchungService,
                                        MitarbeiterService mitarbeiterService,
                                        ZeiterfassungService zeiterfassungService) {
        this.benutzerService = benutzerService;
        this.buchungService = buchungService;
        this.mitarbeiterService = mitarbeiterService;
        this.zeiterfassungService = zeiterfassungService;
    }

    private Mitarbeiter getMitarbeiterProfil(UserDetails userDetails) {
        return mitarbeiterService.findByBenutzerAccountEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalStateException("Kein Mitarbeiterprofil verknüpft"));
    }

    @GetMapping
    public String index() {
        return "redirect:/mitarbeiter/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        List<BuchungListResponse> heuteBuchungen = buchungService
            .findByMitarbeiterHeute(mitarbeiter.getId()).stream()
            .map(BuchungListResponse::from)
            .toList();
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("heuteBuchungen", heuteBuchungen);
        model.addAttribute("offenerEintrag",
            zeiterfassungService.findOffenerEintrag(mitarbeiter).orElse(null));
        return "mitarbeiter/dashboard";
    }

    @GetMapping("/buchungen")
    public String buchungen(@AuthenticationPrincipal UserDetails userDetails,
                            @RequestParam(defaultValue = "kommend") String filter,
                            Model model) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        List<BuchungListResponse> buchungen = switch (filter) {
            case "kommend"   -> buchungService.findByMitarbeiterKommend(mitarbeiter.getId()).stream()
                                    .map(BuchungListResponse::from).toList();
            case "vergangen" -> buchungService.findByMitarbeiterVergangen(mitarbeiter.getId()).stream()
                                    .map(BuchungListResponse::from).toList();
            default          -> buchungService.findByMitarbeiterMitDetails(mitarbeiter.getId()).stream()
                                    .map(BuchungListResponse::from).toList();
        };
        model.addAttribute("mitarbeiter", mitarbeiter);
        model.addAttribute("buchungen", buchungen);
        model.addAttribute("filter", filter);
        return "mitarbeiter/buchungen";
    }

    @PostMapping("/buchungen/{id}/status")
    public String buchungStatusAendern(
            @PathVariable Long id,
            @RequestParam String status,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes ra) {
        try {
            Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
            Buchung buchung = buchungService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Buchung nicht gefunden"));
            if (!buchung.getMitarbeiter().getId().equals(mitarbeiter.getId())) {
                log.warn("Ownership-Verletzung: Mitarbeiter {} versuchte Status {} für Buchung {} zu setzen (Besitzer: {})",
                    mitarbeiter.getId(), status, id, buchung.getMitarbeiter().getId());
                ra.addFlashAttribute("fehler", "Keine Berechtigung für diese Buchung.");
                return "redirect:/mitarbeiter/dashboard";
            }
            String aktion = switch (status) {
                case "BESTAETIGT" -> "bestaetigen";
                case "STORNIERT" -> "stornieren";
                case "ABGESCHLOSSEN" -> "abschliessen";
                default -> "";
            };
            if (!buchung.isAktionErlaubt(aktion)) {
                ra.addFlashAttribute("fehler", "Diese Aktion ist für den aktuellen Buchungsstatus nicht erlaubt.");
                return "redirect:/mitarbeiter/dashboard";
            }
            buchungService.statusAendern(id, BuchungStatus.valueOf(status), null, null);
            ra.addFlashAttribute("erfolg", "Status geändert.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("fehler", e.getMessage());
        }
        return "redirect:/mitarbeiter/dashboard";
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
        LocalDate monatStart = bis.withDayOfMonth(1);
        LocalDate wocheStart = bis.with(java.time.DayOfWeek.MONDAY);

        LocalDate ladeAb = von.isBefore(monatStart) ? von : monatStart;
        var alleEintraege = zeiterfassungService.findZeitraum(mitarbeiter, ladeAb, bis);
        var anzeigeEintraege = alleEintraege.stream()
            .filter(e -> !e.getDatum().isBefore(von))
            .toList();
        var wocheEintraege = alleEintraege.stream()
            .filter(e -> !e.getDatum().isBefore(wocheStart))
            .toList();
        var monatEintraege = alleEintraege.stream()
            .filter(e -> !e.getDatum().isBefore(monatStart))
            .toList();

        model.addAttribute("eintraege", anzeigeEintraege);
        model.addAttribute("tage", tage);

        long wMin = zeiterfassungService.nettoMinuten(wocheEintraege);
        long mMin = zeiterfassungService.nettoMinuten(monatEintraege);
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
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.TIME) java.time.LocalTime neueStartzeit,
            RedirectAttributes redirectAttributes) {
        try {
            Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
            com.projekt.buchungssystem.model.Zeiterfassung eintrag = zeiterfassungService.findById(eintragsId)
                .orElseThrow(() -> new IllegalArgumentException("Eintrag nicht gefunden"));
            if (!eintrag.getMitarbeiter().getId().equals(mitarbeiter.getId())) {
                redirectAttributes.addFlashAttribute("fehler", "Keine Berechtigung.");
                return "redirect:/mitarbeiter/zeiterfassung";
            }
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
            @Valid ZeiterfassungRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte Datum und Startzeit angeben.");
            return "redirect:/mitarbeiter/zeiterfassung";
        }
        try {
            int pause = request.getPauseMinuten() != null ? request.getPauseMinuten() : 0;
            if (pause < 0) {
                redirectAttributes.addFlashAttribute("fehler", "Pausenzeit darf nicht negativ sein.");
                return "redirect:/mitarbeiter/zeiterfassung";
            }
            zeiterfassungService.manuellHinzufuegen(
                getMitarbeiterProfil(userDetails), request.getDatum(), request.getStartUhrzeit(),
                request.getEndUhrzeit(), pause, request.getNotiz());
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
            @Valid VerfuegbarkeitRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte alle Felder ausfüllen.");
            return "redirect:/mitarbeiter/verfuegbarkeit";
        }
        try {
            Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
            mitarbeiterService.verfuegbarkeitHinzufuegen(
                mitarbeiter.getId(), request.getWochentag(),
                request.getStartUhrzeit(), request.getEndUhrzeit());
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
            Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
            boolean gehoertMitarbeiter = mitarbeiterService.findVerfuegbarkeiten(mitarbeiter.getId())
                .stream().anyMatch(v -> v.getId().equals(vid));
            if (!gehoertMitarbeiter) {
                redirectAttributes.addFlashAttribute("fehler", "Keine Berechtigung.");
                return "redirect:/mitarbeiter/verfuegbarkeit";
            }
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
            @Valid ProfilUpdateRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("fehler", "Bitte Vor- und Nachname angeben.");
            return "redirect:/mitarbeiter/profil";
        }
        try {
            Benutzer benutzer = benutzerService.findByEmail(userDetails.getUsername()).orElseThrow();
            benutzerService.profilAktualisieren(benutzer.getId(),
                request.getVorname(), request.getNachname(), request.getTelefon());
            Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
            mitarbeiter.setVorname(request.getVorname());
            mitarbeiter.setNachname(request.getNachname());
            mitarbeiter.setTelefon(request.getTelefon());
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
        return "redirect:/kunden/dashboard";
    }

    /**
     * Schützt CSV-Textfelder vor Formula-Injection (CSV-Injection / DDE-Injection).
     */
    private static String sanitizeCsvText(String value) {
        if (value == null || value.isEmpty()) return "";
        String s = value;
        if ("=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    @GetMapping("/zeiterfassung/export")
    public org.springframework.http.ResponseEntity<byte[]> zeiterfassungExport(
            @AuthenticationPrincipal UserDetails userDetails) {
        Mitarbeiter mitarbeiter = getMitarbeiterProfil(userDetails);
        java.util.List<com.projekt.buchungssystem.model.Zeiterfassung> eintraege =
            zeiterfassungService.findAlle(mitarbeiter);

        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("Datum,Von,Bis,Pause (Min.),Netto (h),Notiz,Manuell\n");

        for (com.projekt.buchungssystem.model.Zeiterfassung e : eintraege) {
            String netto = "";
            if (e.getEndUhrzeit() != null) {
                long min = java.time.Duration.between(e.getStartUhrzeit(), e.getEndUhrzeit())
                               .toMinutes() - e.getPauseMinuten();
                netto = min >= 0 ? String.format("%d:%02d", min / 60, min % 60) : "";
            }
            csv.append(e.getDatum()).append(",")
               .append(e.getStartUhrzeit()).append(",")
               .append(e.getEndUhrzeit() != null ? e.getEndUhrzeit() : "").append(",")
               .append(e.getPauseMinuten()).append(",")
               .append(netto).append(",")
               .append(sanitizeCsvText(e.getNotiz())).append(",")
               .append(e.getManuellBearbeitet() ? "Ja" : "Nein").append("\n");
        }

        byte[] bytes = csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String filename = "zeiterfassung_" + mitarbeiter.getNachname()
            + "_" + java.time.LocalDate.now() + ".csv";
        String encodedFilename = java.net.URLEncoder.encode(filename, java.nio.charset.StandardCharsets.UTF_8)
            .replace("+", "%20");

        return org.springframework.http.ResponseEntity.ok()
            .header("Content-Disposition", "attachment; filename=\"zeiterfassung.csv\"; filename*=UTF-8''" + encodedFilename)
            .contentType(org.springframework.http.MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .body(bytes);
    }
}
