// Login page (session cookie). After login the user goes back to the page they came from.
import { login, safeRedirect } from '../api.js';
import { initPage } from '../layout.js';
import { escapeHtml, showFieldErrors, toast, withBusy } from '../ui.js';

const content = document.getElementById('content');
const redirect = safeRedirect(new URLSearchParams(location.search).get('redirect'));
const user = await initPage('login');
if (user) location.replace(redirect);

content.innerHTML = `
<section class="panel auth-card">
    <h1>Log in</h1>
    <form id="login-form" class="form-grid" novalidate>
        <div class="alert" id="form-error" role="alert"></div>
        <div class="field">
            <label for="email">E-mail</label>
            <input class="input" id="email" name="email" type="email" autocomplete="username" placeholder="name@university.edu.tr" required>
            <span class="field-error" data-error-for="email"></span>
        </div>
        <div class="field">
            <label for="password">Password</label>
            <input class="input" id="password" name="password" type="password" autocomplete="current-password" required>
            <span class="field-error" data-error-for="password"></span>
        </div>
        <button class="btn btn-primary btn-block" type="submit" id="login-btn">Log in</button>
    </form>
    <p class="switch muted">No account? <a href="/register.html?redirect=${encodeURIComponent(redirect)}">Register</a></p>
</section>`;

const form = document.getElementById('login-form');
const formError = document.getElementById('form-error');
form.email.focus();

form.addEventListener('submit', async (e) => {
    e.preventDefault();
    formError.textContent = '';
    const errors = {};
    if (!form.email.value.trim()) errors.email = 'E-mail is required';
    if (!form.password.value) errors.password = 'Password is required';
    showFieldErrors(form, errors);
    if (Object.keys(errors).length) return;

    await withBusy(document.getElementById('login-btn'), async () => {
        try {
            const u = await login(form.email.value.trim(), form.password.value);
            toast(`Welcome, ${u.name}!`);
            location.href = redirect;
        } catch (err) {
            showFieldErrors(form, err.fieldErrors);
            formError.innerHTML = escapeHtml(err.message);
        }
    }, 'Logging in…');
});
