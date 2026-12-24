// Shared light/dark theme logic (extracted from the original JSP pages).
(function () {
    try {
        var savedTheme = localStorage.getItem('theme');
        document.documentElement.setAttribute('data-theme', savedTheme === 'dark' ? 'dark' : 'light');
    } catch (e) {
        document.documentElement.setAttribute('data-theme', 'light');
    }
})();

document.addEventListener('DOMContentLoaded', function () {
    var toggleButton = document.getElementById('theme-toggle');
    if (!toggleButton) {
        return;
    }
    toggleButton.addEventListener('click', function () {
        var currentTheme = document.documentElement.getAttribute('data-theme');
        var newTheme = currentTheme === 'dark' ? 'light' : 'dark';
        document.documentElement.setAttribute('data-theme', newTheme);
        try {
            localStorage.setItem('theme', newTheme);
        } catch (e) {
            // localStorage unavailable; theme simply will not persist.
        }
    });
});
