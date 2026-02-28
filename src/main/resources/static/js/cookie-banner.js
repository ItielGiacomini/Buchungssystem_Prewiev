document.addEventListener('DOMContentLoaded', function () {
    var banner = document.getElementById('cookie-banner');
    if (!banner) return;

    if (localStorage.getItem('cookieHinweisGesehen')) {
        banner.style.display = 'none';
        return;
    }

    banner.style.display = 'flex';

    document.getElementById('cookie-ok').addEventListener('click', function () {
        localStorage.setItem('cookieHinweisGesehen', '1');
        banner.style.display = 'none';
    });
});
