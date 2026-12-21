/* Backupbeacon UI behaviour: confirmations, double-submit guard, password reveal, copy buttons.
   Every form still works as a plain HTML POST when JavaScript is unavailable. */
(function () {
    'use strict';

    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (!form || form.tagName !== 'FORM') {
            return;
        }

        var message = form.getAttribute('data-confirm');
        if (message && !window.confirm(message)) {
            event.preventDefault();
            return;
        }

        if (form.getAttribute('data-submitting') === 'true') {
            event.preventDefault();
            return;
        }
        form.setAttribute('data-submitting', 'true');

        var button = form.querySelector('button[type="submit"]');
        if (button) {
            window.setTimeout(function () {
                button.disabled = true;
                button.classList.add('is-busy');
            }, 0);
        }
    });

    document.addEventListener('click', function (event) {
        var target = event.target;
        if (!target || !target.closest) {
            return;
        }

        var toggle = target.closest('[data-toggle-password]');
        if (toggle) {
            var inputId = toggle.getAttribute('data-toggle-password');
            var input = document.getElementById(inputId);
            if (input) {
                var revealing = input.getAttribute('type') === 'password';
                input.setAttribute('type', revealing ? 'text' : 'password');
                toggle.textContent = revealing ? 'Hide' : 'Show';
                toggle.setAttribute('aria-label', revealing ? 'Hide password' : 'Show password');
            }
            return;
        }

        var copy = target.closest('[data-copy-target]');
        if (copy) {
            var source = document.getElementById(copy.getAttribute('data-copy-target'));
            if (source) {
                var text = source.textContent.trim();
                if (navigator.clipboard && navigator.clipboard.writeText) {
                    navigator.clipboard.writeText(text).then(function () {
                        copy.textContent = 'Copied';
                    }, function () {
                        copy.textContent = 'Select and copy';
                    });
                } else {
                    copy.textContent = 'Select and copy';
                }
            }
            return;
        }

        var demo = target.closest('[data-fill-demo]');
        if (demo) {
            var emailInput = document.getElementById('email');
            var passwordInput = document.getElementById('password');
            if (emailInput) {
                emailInput.value = demo.getAttribute('data-demo-email') || '';
            }
            if (passwordInput) {
                passwordInput.value = 'cenius';
            }
        }
    });
}());
