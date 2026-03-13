package com.projekt.buchungssystem.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import com.projekt.buchungssystem.model.Buchung;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Value("${app.mail.absender:noreply@buchungssystem.de}")
    private String absender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void buchungsbestaetigung(Buchung buchung) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(absender);
            helper.setTo(buchung.getBenutzer().getEmail());
            helper.setSubject("Buchungsbestätigung – " + buchung.getDienstleistung().getName());

            String inhalt = "<html><body>"
                + "<h2>Ihre Buchung wurde erfolgreich erstellt!</h2>"
                + "<table style='border-collapse:collapse;'>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Dienstleistung:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getDienstleistung().getName()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Mitarbeiter:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getMitarbeiter().getVorname()) + " " + HtmlUtils.htmlEscape(buchung.getMitarbeiter().getNachname()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Datum:</td>"
                + "<td style='padding:8px;'>" + buchung.getDatum() + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Uhrzeit:</td>"
                + "<td style='padding:8px;'>" + buchung.getStartUhrzeit() + " – " + buchung.getEndUhrzeit() + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Status:</td>"
                + "<td style='padding:8px;'>Ausstehend</td></tr>"
                + "</table>"
                + "<p>Vielen Dank für Ihre Buchung!</p>"
                + "</body></html>";

            helper.setText(inhalt, true);
            mailSender.send(message);

        } catch (Exception e) {
            log.error("Buchungsbestätigungs-E-Mail konnte nicht gesendet werden", e);
        }
    }

    @Async
    public void buchungBestaetigt(Buchung buchung) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(absender);
            helper.setTo(buchung.getBenutzer().getEmail());
            helper.setSubject("Buchung bestätigt – " + buchung.getDienstleistung().getName());
            String inhalt = "<html><body>"
                + "<h2>Ihre Buchung wurde bestätigt!</h2>"
                + "<table style='border-collapse:collapse;'>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Dienstleistung:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getDienstleistung().getName()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Mitarbeiter:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getMitarbeiter().getVorname()) + " " + HtmlUtils.htmlEscape(buchung.getMitarbeiter().getNachname()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Datum:</td>"
                + "<td style='padding:8px;'>" + buchung.getDatum() + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Uhrzeit:</td>"
                + "<td style='padding:8px;'>" + buchung.getStartUhrzeit() + " – " + buchung.getEndUhrzeit() + "</td></tr>"
                + "</table>"
                + "<p>Wir freuen uns auf Ihren Besuch!</p>"
                + "</body></html>";
            helper.setText(inhalt, true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Bestätigungs-E-Mail (Admin) konnte nicht gesendet werden", e);
        }
    }

    @Async
    public void buchungStorniert(Buchung buchung) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(absender);
            helper.setTo(buchung.getBenutzer().getEmail());
            helper.setSubject("Buchung storniert – " + buchung.getDienstleistung().getName());

            String inhalt = "<html><body>"
                + "<h2>Ihre Buchung wurde storniert.</h2>"
                + "<p>Dienstleistung: <strong>" + HtmlUtils.htmlEscape(buchung.getDienstleistung().getName()) + "</strong></p>"
                + "<p>Datum: <strong>" + buchung.getDatum() + " um " + buchung.getStartUhrzeit() + "</strong></p>"
                + "<p>Bei Fragen stehen wir Ihnen gerne zur Verfügung.</p>"
                + "</body></html>";

            helper.setText(inhalt, true);
            mailSender.send(message);

        } catch (Exception e) {
            log.error("Stornierungs-E-Mail konnte nicht gesendet werden", e);
        }
    }

    @Async
    public void passwortResetLink(String email, String resetLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(absender);
            helper.setTo(email);
            helper.setSubject("Passwort zurücksetzen – Buchungssystem");

            String inhalt = "<html><body>"
                + "<h2>Passwort zurücksetzen</h2>"
                + "<p>Sie haben eine Anfrage zum Zurücksetzen Ihres Passworts gestellt.</p>"
                + "<p><a href='" + resetLink + "' style='background:#3498db;color:white;padding:10px 20px;"
                + "text-decoration:none;border-radius:5px;'>Passwort zurücksetzen</a></p>"
                + "<p>Dieser Link ist 1 Stunde gültig.</p>"
                + "<p>Falls Sie diese Anfrage nicht gestellt haben, ignorieren Sie diese E-Mail.</p>"
                + "</body></html>";

            helper.setText(inhalt, true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Passwort-Reset-E-Mail konnte nicht gesendet werden", e);
        }
    }

    @Async
    public void neueBuchungAnMitarbeiter(Buchung buchung) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(absender);
            helper.setTo(buchung.getMitarbeiter().getEmail());
            helper.setSubject("Neuer Termin – " + buchung.getDienstleistung().getName());

            String inhalt = "<html><body>"
                + "<h2>Sie haben einen neuen Termin!</h2>"
                + "<table style='border-collapse:collapse;'>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Kunde:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getBenutzer().getVorname()) + " " + HtmlUtils.htmlEscape(buchung.getBenutzer().getNachname()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Dienstleistung:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getDienstleistung().getName()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Datum:</td>"
                + "<td style='padding:8px;'>" + buchung.getDatum() + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Uhrzeit:</td>"
                + "<td style='padding:8px;'>" + buchung.getStartUhrzeit() + " – " + buchung.getEndUhrzeit() + "</td></tr>"
                + "</table>"
                + "<p><a href='" + baseUrl + "/mitarbeiter/buchungen'>Zum Mitarbeiterbereich</a></p>"
                + "</body></html>";

            helper.setText(inhalt, true);
            mailSender.send(message);

        } catch (Exception e) {
            log.error("Mitarbeiter-Benachrichtigungs-E-Mail konnte nicht gesendet werden", e);
        }
    }

    @Async
    public void neubuchungAnAdmin(Buchung buchung, String adminEmail) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(absender);
            helper.setTo(adminEmail);
            helper.setSubject("Neue Buchung – " + buchung.getDienstleistung().getName());

            String inhalt = "<html><body>"
                + "<h2>Neue Buchung eingegangen!</h2>"
                + "<table style='border-collapse:collapse;'>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Kunde:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getBenutzer().getVorname()) + " " + HtmlUtils.htmlEscape(buchung.getBenutzer().getNachname()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>E-Mail:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getBenutzer().getEmail()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Dienstleistung:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getDienstleistung().getName()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Mitarbeiter:</td>"
                + "<td style='padding:8px;'>" + HtmlUtils.htmlEscape(buchung.getMitarbeiter().getVorname()) + " " + HtmlUtils.htmlEscape(buchung.getMitarbeiter().getNachname()) + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Datum:</td>"
                + "<td style='padding:8px;'>" + buchung.getDatum() + "</td></tr>"
                + "<tr><td style='padding:8px;font-weight:bold;'>Uhrzeit:</td>"
                + "<td style='padding:8px;'>" + buchung.getStartUhrzeit() + " – " + buchung.getEndUhrzeit() + "</td></tr>"
                + "</table>"
                + "<p><a href='" + baseUrl + "/admin'>Zum Admin Dashboard</a></p>"
                + "</body></html>";

            helper.setText(inhalt, true);
            mailSender.send(message);

        } catch (Exception e) {
            log.error("Admin-Benachrichtigungs-E-Mail konnte nicht gesendet werden", e);
        }
    }
}
