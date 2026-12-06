// Register page: name, university e-mail, password (min. 8) and password confirmation.
import { register, safeRedirect } from '../api.js';
import { initPage } from '../layout.js';
import { escapeHtml, showFieldErrors, toast, withBusy } from '../ui.js';

const content = document.getElementById('content');
const redirect = safeRedirect(new URLSearchParams(location.search).get('redirect'));
const user = await initPage('register');
if (user) location.replace(redirect);

content.innerHTML = `
<section class="panel auth-card">
    <h1>Create account</h1>
    <form id="register-form" class="form-grid" novalidate>
        <div class="alert" id="form-error" role="alert"></div>
        <div class="field">
            <label for="name">Full name</label>
            <input class="input" id="name" name="name" autocomplete="name" maxlength="100" required>
            <span class="field-error" data-error-for="name"></span>
        </div>
        <div class="field">
            <label for="email">University e-mail</label>
            <input class="input" id="email" name="email" type="email" autocomplete="email" maxlength="150" placeholder="name@university.edu.tr" required>
            <span class="muted small">Only university addresses (ending with .edu.tr) can register</span>
            <span class="field-error" data-error-for="email"></span>
        </div>
        <div class="field">
            <label for="password">Password</label>
            <input class="input" id="password" name="password" type="password" autocomplete="new-password" minlength="8" maxlength="72" required>
            <span class="muted small">At least 8 characters</span>
            <span class="field-error" data-error-for="password"></span>
        </div>
        <div class="field">
            <label for="confirm">Confirm password</label>
            <input class="input" id="confirm" name="confirm" type="password" autocomplete="new-password" required>
            <span class="field-error" data-error-for="confirm"></span>
        </div>
        <button class="btn btn-success btn-block" type="submit" id="register-btn">Register</button>
    </form>
    <p class="switch muted">Already have an account? <a href="/login.html?redirect=${encodeURIComponent(redirect)}">Log in</a></p>
</section>`;

const form = document.getElementById('register-form');
const formError = document.getElementById('form-error');
form.name.focus();

function validate() {
    const errors = {};
    if (!form.name.value.trim()) errors.name = 'Name is required';
    const email = form.email.value.trim();
    if (!email) errors.email = 'E-mail is required';
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) errors.email = 'E-mail is not valid';
    if (form.password.value.length < 8) errors.password = 'Password must be at least 8 characters';
    if (form.confirm.value !== form.password.value) errors.confirm = 'Passwords do not match';
    return errors;
}

form.addEventListener('submit', async (e) => {
    e.preventDefault();
    formError.textContent = '';
    const errors = validate();
    showFieldErrors(form, errors);
    if (Object.keys(errors).length) return;

    await withBusy(document.getElementById('register-btn'), async () => {
        try {
            const u = await register(form.name.value.trim(), form.email.value.trim(), form.password.value);
            toast(`Welcome to MealScore, ${u.name}!`);
            location.href = redirect;
        } catch (err) {
            showFieldErrors(form, err.fieldErrors);
            formError.innerHTML = escapeHtml(err.message);
        }
    }, 'Creating account…');
});
