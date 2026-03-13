/* =========================================================
   buchung.js – Neues Buchungsformular (3-Phasen-UI)
   ========================================================= */

'use strict';

// ── State ────────────────────────────────────────────────
const state = {
    dl: null,            // { id, name, dauerMinuten, preis }
    mitarbeiter: [],     // [{ id, vorname, nachname }]
    currentMonth: new Date(),
    calendarData: {},    // { "2026-02-15": { frei, gesamt } }
    termine: [],         // [{ datum, startUhrzeit, mitarbeiterId, maName }]
    activeDatum: null,   // Datum des offenen Popups
    pendingSlots: []     // Slots im Popup noch nicht bestätigt
};

// ── DOM Refs ─────────────────────────────────────────────
const secDL   = document.getElementById('section-dienstleistung');
const secMA   = document.getElementById('section-mitarbeiter');
const secKal  = document.getElementById('section-kalender');
const secNot  = document.getElementById('section-notizen');
const uebersicht   = document.getElementById('termineUebersicht');
const termineList  = document.getElementById('termineList');
const btnWeiter    = document.getElementById('btnWeiter');

const kalenderPlaceholder = document.getElementById('kalenderPlaceholder');
const kalenderInhalt      = document.getElementById('kalenderInhalt');
const kalenderGrid  = document.getElementById('kalenderGrid');
const kalenderLabel = document.getElementById('kalenderMonatLabel');
const kalenderLoad  = document.getElementById('kalenderLoading');

const popup         = document.getElementById('zeitslotPopup');
const popupLabel    = document.getElementById('zeitslotDatumLabel');
const popupLoad     = document.getElementById('zeitslotLoading');
const popupGrid     = document.getElementById('zeitslotGrid');
const btnPopupOk    = document.getElementById('zeitslotBestaetigen');
const btnPopupClose = document.getElementById('zeitslotClose');

const modal         = document.getElementById('buchungModal');
const modalBody     = document.getElementById('buchungModalBody');
const modalFort     = document.getElementById('buchungFortschritt');
const modalFehler   = document.getElementById('buchungFehler');
const btnModalAbb   = document.getElementById('btnModalAbbrechen');
const btnBuchen     = document.getElementById('btnBuchungAbschliessen');

const mdMap = JSON.parse(window.MD_MAP || '{}');

// ── CSRF ─────────────────────────────────────────────────
function getCsrf() {
    return {
        token:  document.querySelector('meta[name="_csrf"]').content,
        header: document.querySelector('meta[name="_csrf_header"]').content,
        param:  '_csrf'   // Spring Security default param name
    };
}

// ── Helpers ───────────────────────────────────────────────
function mitarbeiterIdsParam() {
    return state.mitarbeiter.map(m => m.id).join(',');
}

function formatDatum(dateStr) {
    // "2026-02-15" → "15.02.2026"
    const [y, m, d] = dateStr.split('-');
    return `${d}.${m}.${y}`;
}

function monatName(date) {
    return date.toLocaleDateString('de-DE', { month: 'long', year: 'numeric' });
}

// =========================================================
// PHASE 1 – Dienstleistung
// =========================================================
function initDienstleistungen() {
    document.querySelectorAll('.dl-card').forEach(card => {
        card.addEventListener('click', () => {
            // Erneutes Klicken → Auswahl aufheben
            if (card.classList.contains('selected')) {
                card.classList.remove('selected');
                card.setAttribute('aria-checked', 'false');
                state.dl = null;
                filterMitarbeiter();   // alle MA wieder sichtbar
                refreshKalender();     // Platzhalter zeigen
                return;
            }

            document.querySelectorAll('.dl-card').forEach(c => {
                c.classList.remove('selected');
                c.setAttribute('aria-checked', 'false');
            });
            card.classList.add('selected');
            card.setAttribute('aria-checked', 'true');

            state.dl = {
                id:            parseInt(card.dataset.id),
                name:          card.dataset.name,
                dauerMinuten:  parseInt(card.dataset.dauer),
                preis:         parseFloat(card.dataset.preis)
            };

            filterMitarbeiter();
            refreshKalender();
        });
        card.addEventListener('keydown', function(e) {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                card.click();
            }
        });
    });
}

function filterMitarbeiter() {
    const dlId = state.dl ? state.dl.id : null;
    document.querySelectorAll('.ma-card').forEach(card => {
        const mid = parseInt(card.dataset.id);
        const dlList = mdMap[mid] || [];
        if (!dlId || dlList.includes(dlId)) {
            card.classList.remove('ausgeblendet');
        } else {
            card.classList.add('ausgeblendet');
            card.classList.remove('selected');
            // Aus state.mitarbeiter entfernen falls ausgeblendet
            state.mitarbeiter = state.mitarbeiter.filter(m => m.id !== mid);
        }
    });
    refreshKalender();
}

// =========================================================
// PHASE 2 – Mitarbeiter
// =========================================================
function initMitarbeiter() {
    document.querySelectorAll('.ma-card').forEach(card => {
        card.addEventListener('click', () => {
            if (card.classList.contains('ausgeblendet')) return;

            const mid = parseInt(card.dataset.id);
            const idx = state.mitarbeiter.findIndex(m => m.id === mid);

            if (idx === -1) {
                card.classList.add('selected');
                card.setAttribute('aria-checked', 'true');
                state.mitarbeiter.push({
                    id:       mid,
                    vorname:  card.dataset.vorname,
                    nachname: card.dataset.nachname
                });
            } else {
                card.classList.remove('selected');
                card.setAttribute('aria-checked', 'false');
                state.mitarbeiter.splice(idx, 1);
            }
            refreshKalender();
        });
        card.addEventListener('keydown', function(e) {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                card.click();
            }
        });
    });
}

function refreshKalender() {
    if (state.dl && state.mitarbeiter.length > 0) {
        kalenderPlaceholder.style.display = 'none';
        kalenderInhalt.style.display = '';
        loadCalendarData();
    } else {
        kalenderPlaceholder.style.display = '';
        kalenderInhalt.style.display = 'none';
        kalenderGrid.innerHTML = '';
    }
}

// =========================================================
// PHASE 3 – Kalender
// =========================================================
function initKalender() {
    document.getElementById('kalenderPrev').addEventListener('click', () => {
        state.currentMonth.setMonth(state.currentMonth.getMonth() - 1);
        loadCalendarData();
    });
    document.getElementById('kalenderNext').addEventListener('click', () => {
        state.currentMonth.setMonth(state.currentMonth.getMonth() + 1);
        loadCalendarData();
    });
}

async function loadCalendarData() {
    if (!state.dl || state.mitarbeiter.length === 0) return;

    kalenderLoad.style.display = '';
    kalenderGrid.innerHTML = '';

    const monat = `${state.currentMonth.getFullYear()}-${String(state.currentMonth.getMonth() + 1).padStart(2, '0')}`;
    const url   = `/api/buchungen/verfuegbarkeit?mitarbeiterIds=${mitarbeiterIdsParam()}&dienstleistungId=${state.dl.id}&monat=${monat}`;

    try {
        const res  = await fetch(url);
        state.calendarData = await res.json();
    } catch (e) {
        state.calendarData = {};
    }

    kalenderLoad.style.display = 'none';
    renderCalendar();
}

function renderCalendar() {
    kalenderGrid.innerHTML = '';
    kalenderLabel.textContent = monatName(state.currentMonth);

    // Wochentag-Header Mo–So
    const wochentage = ['Mo', 'Di', 'Mi', 'Do', 'Fr', 'Sa', 'So'];
    wochentage.forEach(t => {
        const h = document.createElement('div');
        h.className = 'kalender-wochentag';
        h.textContent = t;
        kalenderGrid.appendChild(h);
    });

    const year  = state.currentMonth.getFullYear();
    const month = state.currentMonth.getMonth();
    const ersterTag = new Date(year, month, 1);
    // JS: 0=So, 1=Mo … → Umrechnen auf 0=Mo
    const startWt = (ersterTag.getDay() + 6) % 7;

    // Leere Zellen vor dem 1.
    for (let i = 0; i < startWt; i++) {
        const leer = document.createElement('div');
        leer.className = 'kalender-tag kalender-leer';
        kalenderGrid.appendChild(leer);
    }

    const tageImMonat = new Date(year, month + 1, 0).getDate();
    const heute = new Date();
    heute.setHours(0, 0, 0, 0);

    for (let d = 1; d <= tageImMonat; d++) {
        const datum      = new Date(year, month, d);
        const datumStr   = `${year}-${String(month + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
        const tagInfo    = state.calendarData[datumStr];
        const vergangen  = datum < heute;

        const cell = document.createElement('div');
        cell.className = 'kalender-tag';
        cell.dataset.datum = datumStr;

        const numEl = document.createElement('span');
        numEl.className = 'kalender-tag-zahl';
        numEl.textContent = d;
        cell.appendChild(numEl);

        if (vergangen) {
            cell.classList.add('tag-vergangen');
        } else if (!tagInfo || tagInfo.gesamt === 0) {
            cell.classList.add('tag-kein-angebot');
        } else if (tagInfo.frei === 0) {
            cell.classList.add('tag-rot');
        } else if (tagInfo.frei <= 2) {
            cell.classList.add('tag-gruen-hell');
        } else {
            cell.classList.add('tag-gruen-kraeftig');
        }

        // Bereits gewählte Termine
        if (state.termine.some(t => t.datum === datumStr)) {
            cell.classList.add('tag-gewaehlt');
        }

        // Tooltip
        if (tagInfo && !vergangen) {
            const tip = document.createElement('span');
            tip.className = 'tooltip';
            tip.textContent = `${tagInfo.frei} von ${tagInfo.gesamt} frei`;
            cell.appendChild(tip);
        }

        // Klick → Popup (nur wenn verfügbar)
        if (!vergangen && tagInfo && tagInfo.frei > 0) {
            cell.addEventListener('click', () => openPopup(datumStr));
        }

        kalenderGrid.appendChild(cell);
    }
}

// =========================================================
// ZEITSLOT-POPUP
// =========================================================
async function openPopup(datum) {
    state.activeDatum   = datum;
    state.pendingSlots  = [];

    popupLabel.textContent = formatDatum(datum);
    popupLoad.style.display  = '';
    popupGrid.innerHTML      = '';
    btnPopupOk.style.display = 'none';
    popup.style.display = '';
    document.body.style.overflow = 'hidden';

    const url = `/api/buchungen/zeitslots-tag?mitarbeiterIds=${mitarbeiterIdsParam()}&dienstleistungId=${state.dl.id}&datum=${datum}`;
    try {
        const res   = await fetch(url);
        const slots = await res.json();
        popupLoad.style.display = 'none';
        renderZeitslotGrid(slots);
    } catch (e) {
        popupLoad.textContent = 'Fehler beim Laden der Zeitslots.';
    }
}

function renderZeitslotGrid(slots) {
    popupGrid.innerHTML = '';

    if (slots.length === 0) {
        popupGrid.textContent = 'Keine Zeitslots verfügbar.';
        return;
    }

    slots.forEach(slot => {
        const btn = document.createElement('button');
        btn.type      = 'button';
        btn.textContent = slot.uhrzeit.substring(0, 5); // "09:00"
        btn.className = 'slot-btn';

        const bereitsGewaehlt = state.termine.some(
            t => t.datum === state.activeDatum && t.startUhrzeit === slot.uhrzeit
        );

        if (bereitsGewaehlt) {
            btn.classList.add('gewaehlt');
            btn.disabled = true;
        } else if (!slot.verfuegbar) {
            btn.classList.add('besetzt');
            btn.disabled = true;
        } else {
            btn.classList.add('verfuegbar');
            btn.addEventListener('click', () => togglePendingSlot(btn, slot));
        }

        popupGrid.appendChild(btn);
    });
}

function togglePendingSlot(btn, slot) {
    const idx = state.pendingSlots.findIndex(s => s.uhrzeit === slot.uhrzeit);
    if (idx === -1) {
        state.pendingSlots.push(slot);
        btn.classList.add('gewaehlt');
        btn.classList.remove('verfuegbar');
    } else {
        state.pendingSlots.splice(idx, 1);
        btn.classList.remove('gewaehlt');
        btn.classList.add('verfuegbar');
    }
    btnPopupOk.style.display = state.pendingSlots.length > 0 ? '' : 'none';
}

function closePopup() {
    popup.style.display = 'none';
    document.body.style.overflow = '';
    state.activeDatum  = null;
    state.pendingSlots = [];
}

function bestaetigenSlots() {
    const datum = state.activeDatum;

    state.pendingSlots.forEach(slot => {
        const ma = state.mitarbeiter.find(m => m.id === slot.mitarbeiterId)
                   || { vorname: 'Beliebig', nachname: '' };

        // Duplikat verhindern
        const dup = state.termine.some(
            t => t.datum === datum && t.startUhrzeit === slot.uhrzeit
        );
        if (!dup) {
            state.termine.push({
                datum,
                startUhrzeit:  slot.uhrzeit,
                mitarbeiterId: slot.mitarbeiterId,
                maName:        `${ma.vorname} ${ma.nachname}`.trim()
            });
            // Hold beim Server anlegen (fire-and-forget)
            const csrf = getCsrf();
            fetch('/api/buchungen/slot-hold', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    [csrf.header]: csrf.token
                },
                body: new URLSearchParams({
                    mitarbeiterId:    slot.mitarbeiterId,
                    datum:            datum,
                    startUhrzeit:     slot.uhrzeit,
                    dienstleistungId: state.dl.id
                }).toString()
            });
        }
    });

    closePopup();
    updateTermineList();
    renderCalendar();        // Tag blau markieren
}

// =========================================================
// TERMIN-ÜBERSICHT
// =========================================================
function updateTermineList() {
    termineList.innerHTML = '';

    if (state.termine.length === 0) {
        uebersicht.style.display = 'none';
        secNot.style.display     = 'none';
        btnWeiter.style.display  = 'none';
        return;
    }

    state.termine.forEach((t, idx) => {
        const li = document.createElement('li');
        li.className = 'termin-item';

        li.innerHTML = `
            <span class="termin-info">
                <strong>${formatDatum(t.datum)}</strong>
                um ${t.startUhrzeit.substring(0, 5)} Uhr
                · ${state.dl.name}
                · ${t.maName}
            </span>
            <button type="button" class="termin-remove" aria-label="Entfernen">&#x2715;</button>
        `;

        li.querySelector('.termin-remove').addEventListener('click', () => {
            // Hold beim Server freigeben (fire-and-forget)
            const csrf = getCsrf();
            fetch('/api/buchungen/slot-hold?' + new URLSearchParams({
                mitarbeiterId: t.mitarbeiterId,
                datum:         t.datum,
                startUhrzeit:  t.startUhrzeit
            }).toString(), {
                method:  'DELETE',
                headers: { [csrf.header]: csrf.token }
            });
            state.termine.splice(idx, 1);
            updateTermineList();
            renderCalendar();
        });

        termineList.appendChild(li);
    });

    uebersicht.style.display = '';
    secNot.style.display     = '';
    btnWeiter.style.display  = '';
}

// =========================================================
// BUCHUNGS-MODAL
// =========================================================
function openModal() {
    modalBody.innerHTML   = '';
    modalFehler.style.display = 'none';
    modalFort.style.display   = 'none';

    state.termine.forEach(t => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>${formatDatum(t.datum)}</td>
            <td>${t.startUhrzeit.substring(0, 5)} Uhr</td>
            <td>${state.dl.name}</td>
            <td>${t.maName}</td>
        `;
        modalBody.appendChild(tr);
    });

    modal.style.display = '';
    document.body.style.overflow = 'hidden';
}

function closeModal() {
    modal.style.display = 'none';
    document.body.style.overflow = '';
}

async function submitBuchungen() {
    const csrf    = getCsrf();
    const notizen = document.getElementById('notizen').value;

    btnBuchen.disabled = true;
    modalFehler.style.display = 'none';
    modalFort.style.display   = '';

    let fehler = null;

    for (const t of state.termine) {
        const body = new URLSearchParams();
        body.append('mitarbeiterId',    t.mitarbeiterId);
        body.append('dienstleistungId', state.dl.id);
        body.append('datum',            t.datum);
        body.append('startUhrzeit',     t.startUhrzeit);
        body.append('notizen',          notizen);

        try {
            const res = await fetch('/kunden/buchungen/neu', {
                method:  'POST',
                headers: {
                    'Content-Type':  'application/x-www-form-urlencoded',
                    [csrf.header]:   csrf.token
                },
                body:     body.toString(),
                redirect: 'manual'   // Redirect nicht automatisch folgen
            });

            // Spring gibt 302 zurück – bei redirect:manual kommt opaqueredirect
            if (res.type === 'opaqueredirect' || res.ok || res.status === 302) {
                continue;   // Erfolg
            }

            fehler = `Fehler bei ${formatDatum(t.datum)} ${t.startUhrzeit}: HTTP ${res.status}`;
            break;
        } catch (e) {
            fehler = `Netzwerkfehler: ${e.message}`;
            break;
        }
    }

    modalFort.style.display = 'none';
    btnBuchen.disabled = false;

    if (fehler) {
        modalFehler.textContent   = fehler;
        modalFehler.style.display = '';
    } else {
        // Alle Holds freigeben (Buchung abgeschlossen)
        const csrf = getCsrf();
        await fetch('/api/buchungen/slot-hold-release', {
            method:  'POST',
            headers: { [csrf.header]: csrf.token }
        }).catch(() => {});
        // Alle Buchungen erfolgreich → Dashboard
        window.location.href = '/kunden/dashboard';
    }
}

// =========================================================
// Event Listener initialisieren
// =========================================================
function initEventListeners() {
    // Popup schließen
    btnPopupClose.addEventListener('click', closePopup);
    popup.addEventListener('click', e => {
        if (e.target === popup) closePopup();
    });

    // Popup bestätigen
    btnPopupOk.addEventListener('click', bestaetigenSlots);

    // "Weiter zur Buchung"
    btnWeiter.addEventListener('click', openModal);

    // Modal abbrechen
    btnModalAbb.addEventListener('click', closeModal);
    modal.addEventListener('click', e => {
        if (e.target === modal) closeModal();
    });

    // Buchung abschließen
    btnBuchen.addEventListener('click', submitBuchungen);

    // ESC schließt Popup und Modal
    document.addEventListener('keydown', e => {
        if (e.key === 'Escape') {
            if (popup.style.display !== 'none') closePopup();
            if (modal.style.display !== 'none') closeModal();
        }
    });
}

// =========================================================
// Bootstrap
// =========================================================
initDienstleistungen();
initMitarbeiter();
initKalender();
initEventListeners();

// Page-Unload: alle Holds der Session freigeben.
// sendBeacon sendet POST → eigener /slot-hold-release Endpoint.
window.addEventListener('beforeunload', function() {
    const csrf = getCsrf();
    // URLSearchParams (not .toString()) → Content-Type: application/x-www-form-urlencoded
    // so Spring Security can read the CSRF token from the body.
    navigator.sendBeacon(
        '/api/buchungen/slot-hold-release',
        new URLSearchParams({ [csrf.param]: csrf.token })
    );
});
