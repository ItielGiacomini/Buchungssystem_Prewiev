-- =============================================================
-- Testdaten – Buchungssystem
-- Jede Anweisung einzeln ausführen ODER alle auf einmal.
-- Voraussetzung: Schema-SQL wurde bereits ausgeführt.
-- =============================================================

USE buchungssystem;

-- ── 0. Dienstleistungen (falls noch keine vorhanden) ─────────
INSERT IGNORE INTO dienstleistung (name, beschreibung, dauer_minuten, preis, aktiv) VALUES
('Beratungsgespräch',  'Allgemeines Beratungsgespräch', 60,  49.00, 1),
('Standardservice',    'Standard-Behandlung',           45,  35.00, 1),
('Premium-Paket',      'Erweitertes Premium-Angebot',   90,  89.00, 1);

-- ── 1. Mitarbeiter einfügen (IGNORE = kein Fehler wenn schon vorhanden) ──
INSERT IGNORE INTO mitarbeiter (vorname, nachname, email, telefon, aktiv, beschaeftigung) VALUES
('Anna',  'Müller',  'anna.mueller@buchung.de',  '0151-11111111', 1, 'VOLLZEIT'),
('Ben',   'Schmidt', 'ben.schmidt@buchung.de',   '0152-22222222', 1, 'TEILZEIT'),
('Clara', 'Wagner',  'clara.wagner@buchung.de',  '0153-33333333', 1, 'TEILZEIT');

-- ── 2. IDs laden ──────────────────────────────────────────────
SET @anna  = (SELECT id FROM mitarbeiter WHERE email = 'anna.mueller@buchung.de');
SET @ben   = (SELECT id FROM mitarbeiter WHERE email = 'ben.schmidt@buchung.de');
SET @clara = (SELECT id FROM mitarbeiter WHERE email = 'clara.wagner@buchung.de');

-- ── 3. Dienstleistungen verknüpfen (IGNORE = kein Fehler bei Duplikat) ───
INSERT IGNORE INTO mitarbeiter_dienstleistung (mitarbeiter_id, dienstleistung_id)
SELECT @anna, id FROM dienstleistung WHERE aktiv = 1;

INSERT IGNORE INTO mitarbeiter_dienstleistung (mitarbeiter_id, dienstleistung_id)
SELECT @ben, id FROM dienstleistung WHERE aktiv = 1;

INSERT IGNORE INTO mitarbeiter_dienstleistung (mitarbeiter_id, dienstleistung_id)
SELECT @clara, id FROM dienstleistung WHERE aktiv = 1;

-- ── 4. Verfügbarkeiten ────────────────────────────────────────
-- Anna: Mo–Fr 08:00–16:00
INSERT IGNORE INTO verfuegbarkeit (mitarbeiter_id, wochentag, start_uhrzeit, end_uhrzeit) VALUES
(@anna, 1, '08:00:00', '16:00:00'),
(@anna, 2, '08:00:00', '16:00:00'),
(@anna, 3, '08:00:00', '16:00:00'),
(@anna, 4, '08:00:00', '16:00:00'),
(@anna, 5, '08:00:00', '16:00:00');

-- Ben: Mo–Mi 09:00–17:00, Do–Fr 10:00–18:00
INSERT IGNORE INTO verfuegbarkeit (mitarbeiter_id, wochentag, start_uhrzeit, end_uhrzeit) VALUES
(@ben, 1, '09:00:00', '17:00:00'),
(@ben, 2, '09:00:00', '17:00:00'),
(@ben, 3, '09:00:00', '17:00:00'),
(@ben, 4, '10:00:00', '18:00:00'),
(@ben, 5, '10:00:00', '18:00:00');

-- Clara: Di, Do, Sa 09:00–15:00
INSERT IGNORE INTO verfuegbarkeit (mitarbeiter_id, wochentag, start_uhrzeit, end_uhrzeit) VALUES
(@clara, 2, '09:00:00', '15:00:00'),
(@clara, 4, '09:00:00', '15:00:00'),
(@clara, 6, '09:00:00', '15:00:00');

-- ── 5. Zeiterfassung (letzte 30 Tage) ────────────────────────
-- IDs neu laden (falls Block separat ausgeführt wird)
SET @anna  = (SELECT id FROM mitarbeiter WHERE email = 'anna.mueller@buchung.de');
SET @ben   = (SELECT id FROM mitarbeiter WHERE email = 'ben.schmidt@buchung.de');
SET @clara = (SELECT id FROM mitarbeiter WHERE email = 'clara.wagner@buchung.de');

-- Abgeschlossene Einträge (manuell_bearbeitet = 0 → Stempel, 1 → manuell)
INSERT INTO zeiterfassung (mitarbeiter_id, datum, start_uhrzeit, end_uhrzeit, pause_minuten, notiz, manuell_bearbeitet) VALUES
-- Anna – Vollzeit Mo–Fr
(@anna, CURDATE() - INTERVAL 1 DAY,  '08:02:00', '16:05:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 2 DAY,  '08:00:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 3 DAY,  '07:55:00', '16:10:00', 45, 'Teammeeting',        0),
(@anna, CURDATE() - INTERVAL 4 DAY,  '08:05:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 7 DAY,  '08:00:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 8 DAY,  '08:10:00', '16:15:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 9 DAY,  '08:00:00', '14:00:00', 0,  'Früher gegangen',    1),
(@anna, CURDATE() - INTERVAL 10 DAY, '08:00:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 11 DAY, '08:00:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 14 DAY, '08:00:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 15 DAY, '08:00:00', '17:30:00', 30, 'Überstunden Projekt',1),
(@anna, CURDATE() - INTERVAL 16 DAY, '08:00:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 21 DAY, '08:00:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 22 DAY, '08:00:00', '16:00:00', 30, NULL,                 0),
(@anna, CURDATE() - INTERVAL 28 DAY, '08:00:00', '16:00:00', 30, NULL,                 0),

-- Ben – Teilzeit Mo–Mi + Do–Fr
(@ben, CURDATE() - INTERVAL 1 DAY,  '09:00:00', '13:00:00', 0,  NULL,                  0),
(@ben, CURDATE() - INTERVAL 2 DAY,  '09:05:00', '17:00:00', 30, NULL,                  0),
(@ben, CURDATE() - INTERVAL 3 DAY,  '09:00:00', '17:00:00', 30, 'Schulung intern',     0),
(@ben, CURDATE() - INTERVAL 7 DAY,  '09:00:00', '17:00:00', 30, NULL,                  0),
(@ben, CURDATE() - INTERVAL 8 DAY,  '10:00:00', '18:00:00', 30, NULL,                  0),
(@ben, CURDATE() - INTERVAL 9 DAY,  '09:00:00', '17:00:00', 45, NULL,                  0),
(@ben, CURDATE() - INTERVAL 10 DAY, '09:00:00', '12:00:00', 0,  'Halber Tag',          1),
(@ben, CURDATE() - INTERVAL 14 DAY, '09:00:00', '17:00:00', 30, NULL,                  0),
(@ben, CURDATE() - INTERVAL 15 DAY, '10:00:00', '18:00:00', 30, NULL,                  0),
(@ben, CURDATE() - INTERVAL 21 DAY, '09:00:00', '17:00:00', 30, NULL,                  0),

-- Clara – Teilzeit Di, Do, Sa
(@clara, CURDATE() - INTERVAL 2 DAY,  '09:00:00', '15:00:00', 30, NULL,                0),
(@clara, CURDATE() - INTERVAL 4 DAY,  '09:00:00', '15:00:00', 30, NULL,                0),
(@clara, CURDATE() - INTERVAL 9 DAY,  '09:00:00', '15:00:00', 30, NULL,                0),
(@clara, CURDATE() - INTERVAL 11 DAY, '09:00:00', '13:30:00', 0,  'Früher gegangen',   1),
(@clara, CURDATE() - INTERVAL 16 DAY, '09:00:00', '15:00:00', 30, NULL,                0),
(@clara, CURDATE() - INTERVAL 18 DAY, '09:00:00', '15:00:00', 30, NULL,                0),
(@clara, CURDATE() - INTERVAL 23 DAY, '09:00:00', '15:00:00', 30, NULL,                0),
(@clara, CURDATE() - INTERVAL 25 DAY, '09:00:00', '15:00:00', 30, 'Kundenbesuch',      0);

-- ── 6. Kontrollabfrage ────────────────────────────────────────
SELECT
    m.id,
    m.vorname,
    m.nachname,
    m.beschaeftigung,
    CASE v.wochentag
        WHEN 1 THEN 'Mo' WHEN 2 THEN 'Di' WHEN 3 THEN 'Mi'
        WHEN 4 THEN 'Do' WHEN 5 THEN 'Fr' WHEN 6 THEN 'Sa' WHEN 7 THEN 'So'
    END AS tag,
    v.start_uhrzeit,
    v.end_uhrzeit
FROM mitarbeiter m
JOIN verfuegbarkeit v ON v.mitarbeiter_id = m.id
WHERE m.email IN ('anna.mueller@buchung.de','ben.schmidt@buchung.de','clara.wagner@buchung.de')
ORDER BY m.id, v.wochentag;

-- Zeiterfassung prüfen
SELECT m.vorname, z.datum, z.start_uhrzeit, z.end_uhrzeit, z.pause_minuten, z.manuell_bearbeitet
FROM zeiterfassung z
JOIN mitarbeiter m ON m.id = z.mitarbeiter_id
WHERE m.email IN ('anna.mueller@buchung.de','ben.schmidt@buchung.de','clara.wagner@buchung.de')
ORDER BY m.id, z.datum DESC;
