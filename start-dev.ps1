# ============================================================
#  Buchungssystem – Entwicklungsserver starten (PowerShell)
#  Verwendung: .\start-dev.ps1
# ============================================================

# Prüfen ob .env existiert
if (-Not (Test-Path ".env")) {
    Write-Host "FEHLER: .env-Datei nicht gefunden!" -ForegroundColor Red
    Write-Host "Kopiere zuerst: Copy-Item .env.example .env"
    Write-Host "Dann fülle deine Credentials ein."
    exit 1
}

# Umgebungsvariablen aus .env laden
Get-Content ".env" | Where-Object { $_ -notmatch '^#' -and $_.Trim() -ne '' } | ForEach-Object {
    $key, $value = $_ -split '=', 2
    [System.Environment]::SetEnvironmentVariable($key.Trim(), $value.Trim(), 'Process')
}

Write-Host "Umgebungsvariablen geladen (DB: $env:DB_USERNAME@localhost)" -ForegroundColor Green
Write-Host "App-URL: $env:APP_BASE_URL" -ForegroundColor Green
Write-Host "Starte Spring Boot..."
Write-Host "------------------------------------------------------------"

.\mvnw.cmd spring-boot:run
