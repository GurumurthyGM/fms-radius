/*
 * Small progressive enhancements for the admin UI. Kept in an external file
 * (no inline scripts) so the Content-Security-Policy can forbid inline JS.
 */
document.addEventListener('DOMContentLoaded', () => {
    // Ask for confirmation on destructive forms: <form data-confirm="Delete X?">
    document.querySelectorAll('form[data-confirm]').forEach(form => {
        form.addEventListener('submit', event => {
            if (!window.confirm(form.dataset.confirm)) {
                event.preventDefault();
            }
        });
    });

    // Show/hide a password field: <button data-toggle-password="#fieldId">
    document.querySelectorAll('[data-toggle-password]').forEach(btn => {
        btn.addEventListener('click', () => {
            const input = document.querySelector(btn.dataset.togglePassword);
            if (!input) return;
            const show = input.type === 'password';
            input.type = show ? 'text' : 'password';
            const icon = btn.querySelector('.material-symbols-rounded');
            if (icon) icon.textContent = show ? 'visibility_off' : 'visibility';
        });
    });

    // Generate a strong random secret into a field: <button data-generate-secret="#fieldId">
    document.querySelectorAll('[data-generate-secret]').forEach(btn => {
        btn.addEventListener('click', () => {
            const input = document.querySelector(btn.dataset.generateSecret);
            if (!input) return;
            const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789';
            const bytes = new Uint32Array(32);
            window.crypto.getRandomValues(bytes);
            input.value = Array.from(bytes, b => alphabet[b % alphabet.length]).join('');
            input.type = 'text';
        });
    });

    // Auto-dismiss success alerts after a few seconds.
    document.querySelectorAll('.alert-success').forEach(alert => {
        setTimeout(() => window.bootstrap?.Alert.getOrCreateInstance(alert).close(), 6000);
    });
});
