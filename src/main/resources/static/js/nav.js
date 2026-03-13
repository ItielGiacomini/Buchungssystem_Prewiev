(function () {
    var toggle  = document.getElementById('navToggle');
    var close   = document.getElementById('navClose');
    var sideNav = document.getElementById('sideNav');
    var overlay = document.getElementById('navOverlay');

    if (!toggle || !sideNav) return;

    function openNav() {
        sideNav.classList.add('open');
        sideNav.setAttribute('aria-hidden', 'false');
        overlay.classList.add('active');
        document.body.style.overflow = 'hidden';
        // Focus auf ersten Link setzen
        var firstLink = sideNav.querySelector('a, button');
        if (firstLink) firstLink.focus();
    }

    function closeNav() {
        sideNav.classList.remove('open');
        sideNav.setAttribute('aria-hidden', 'true');
        overlay.classList.remove('active');
        document.body.style.overflow = '';
        toggle.focus();
    }

    toggle.addEventListener('click', openNav);
    close.addEventListener('click', closeNav);
    overlay.addEventListener('click', closeNav);

    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') closeNav();
    });

    // --- Dark Mode ---
    var darkToggle = document.getElementById('darkToggle');

    function applyDark(dark) {
        document.documentElement.classList.toggle('dark', dark);
    }

    // Init: localStorage hat Vorrang, sonst System-Präferenz
    var saved = localStorage.getItem('darkMode');
    if (saved !== null) {
        applyDark(saved === 'true');
    } else {
        applyDark(window.matchMedia('(prefers-color-scheme: dark)').matches);
    }

    if (darkToggle) {
        darkToggle.addEventListener('click', function () {
            var isDark = document.documentElement.classList.contains('dark');
            applyDark(!isDark);
            localStorage.setItem('darkMode', String(!isDark));
        });
    }

    // System-Präferenz live überwachen (nur wenn kein manueller Wert gesetzt)
    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', function (e) {
        if (localStorage.getItem('darkMode') === null) applyDark(e.matches);
    });
}());
