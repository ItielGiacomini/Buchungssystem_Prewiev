#!/bin/bash
# ============================================================
#  Buchungssystem – Entwicklungsserver starten
#  Verwendung: ./start-dev.sh
# ============================================================

# Prüfen ob .env existiert
if [ ! -f .env ]; then
    echo "FEHLER: .env-Datei nicht gefunden!"
    echo "Kopiere zuerst: cp .env.example .env"
    echo "Dann fülle deine Credentials ein."
    exit 1
fi

# Umgebungsvariablen aus .env laden
set -a
source .env
set +a

echo "✓ Umgebungsvariablen geladen (DB: $DB_USERNAME@localhost)"
echo "✓ App-URL: $APP_BASE_URL"
echo "Starte Spring Boot..."
echo "------------------------------------------------------------"

./mvnw spring-boot:run
