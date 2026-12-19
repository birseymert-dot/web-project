// MealScore – shared navbar (changes with login state), theme switch, admin sidebar.
import { getCurrentUser, logout } from './api.js';
import { escapeHtml, toast } from './ui.js';

const THEME_KEY = 'mealscore-theme';

function currentTheme() {
    const set = document.documentElement.dataset.theme;
    if (set) return set;
    return matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

function toggleTheme() {
    const next = currentTheme() === 'dark' ? 'light' : 'dark';
    document.documentElement.dataset.theme = next;
    try { localStorage.setItem(THEME_KEY, next); } catch { /* storage not available */ }
    updateThemeButton();
    document.dispatchEvent(new CustomEvent('themechange', { detail: next }));
}

function updateThemeButton() {
    const btn = document.getElementById('theme-btn');
    if (!btn) return;
    const dark = currentTheme() === 'dark';
    btn.textContent = dark ? '☀️' : '🌙';
    btn.title = dark ? 'Switch to light mode' : 'Switch to dark mode';
    btn.setAttribute('aria-label', btn.title);
}

const LINKS = [
    { key: 'today', href: '/index.html', text: 'Today' },
    { key: 'weekly', href: '/weekly.html', text: 'Weekly Menu' },
    { key: 'top', href: '/top.html', text: 'Top Meals' },
    { key: 'search', href: '/search.html', text: 'Search' },
    // students see their own ratings; admins (who cannot rate) see everyone's ratings instead
    { key: 'my-ratings', href: '/my-ratings.html', text: 'My Ratings', auth: true, student: true },
    { key: 'all-ratings', href: '/admin/ratings.html', text: 'All Ratings', admin: true },
    { key: 'admin', href: '/admin/meals.html', text: 'Admin Panel', admin: true },
];

/**
 * Renders the navbar into #navbar and returns the logged-in user (or null).
 * @param {string} active key of the current page
 */
export async function initPage(active) {
    let user = null;
    try {
        user = await getCurrentUser();
    } catch {
        user = null;
    }
    renderNavbar(active, user);
    renderFooter();
    return user;
}

function renderNavbar(active, user) {
    const host = document.getElementById('navbar');
    if (!host) return;
    const links = LINKS
        .filter((l) => (!l.auth || user) && (!l.admin || user?.role === 'ADMIN')
            && (!l.student || user?.role !== 'ADMIN'))
        .map((l) => `<a href="${l.href}" class="${l.key === active ? 'active' : ''} ${l.admin ? 'admin-link' : ''}"
            ${l.key === active ? 'aria-current="page"' : ''}>${l.text}</a>`)
        .join('');

    const right = user
        ? `<span class="nav-user" title="${escapeHtml(user.email)}">👤 ${escapeHtml(user.name)}</span>
           <button class="nav-btn ghost" id="logout-btn" type="button">Log out</button>`
        : `<a class="nav-btn" href="/login.html?redirect=${encodeURIComponent(location.pathname + location.search)}">Log in</a>`;

    host.innerHTML = `
    <header class="navbar">
        <div class="container nav-inner">
            <a class="brand" href="/index.html"><span aria-hidden="true">🍽️</span> MealScore</a>
            <nav class="nav-links" id="nav-links" aria-label="Main">${links}</nav>
            <div class="nav-right">
                <button class="icon-btn" id="theme-btn" type="button"></button>
                ${right}
                <button class="icon-btn nav-toggle" id="nav-toggle" type="button" aria-label="Menu"
                    aria-expanded="false" aria-controls="nav-links">☰</button>
            </div>
        </div>
    </header>`;

    updateThemeButton();
    document.getElementById('theme-btn').addEventListener('click', toggleTheme);
    const header = host.querySelector('.navbar');
    const toggle = document.getElementById('nav-toggle');
    toggle.addEventListener('click', () => {
        const open = header.classList.toggle('open');
        toggle.setAttribute('aria-expanded', String(open));
    });
    document.getElementById('logout-btn')?.addEventListener('click', async () => {
        try {
            await logout();
            toast('You have been logged out', 'info');
            setTimeout(() => { location.href = '/index.html'; }, 400);
        } catch (err) {
            toast(err.message, 'error');
        }
    });
}

function renderFooter() {
    if (document.querySelector('.site-footer') || document.body.dataset.noFooter !== undefined) return;
    const footer = document.createElement('footer');
    footer.className = 'site-footer';
    footer.innerHTML = 'MealScore · University Cafeteria Menu &amp; Meal Rating System · Meal photos: '
        + '<a href="https://www.themealdb.com" target="_blank" rel="noopener">TheMealDB</a>';
    document.body.append(footer);
}

// ---------- admin ----------

const ADMIN_LINKS = [
    { key: 'meals', href: '/admin/meals.html', text: 'Meals', icon: '🍲' },
    { key: 'menus', href: '/admin/menus.html', text: 'Menus', icon: '📅' },
    { key: 'ratings', href: '/admin/ratings.html', text: 'All Ratings', icon: '⭐', nav: 'all-ratings' },
    { key: 'comments', href: '/admin/comments.html', text: 'Comments', icon: '💬' },
    { key: 'stats', href: '/admin/stats.html', text: 'Statistics', icon: '📊' },
];

/** Navbar + admin sidebar. Non-admins are sent back to the home page. */
export async function initAdminPage(active) {
    document.body.dataset.noFooter = '';
    const user = await initPage(ADMIN_LINKS.find((l) => l.key === active)?.nav ?? 'admin');
    if (!user) {
        location.href = '/login.html?redirect=' + encodeURIComponent(location.pathname);
        return null;
    }
    if (user.role !== 'ADMIN') {
        location.href = '/index.html';
        return null;
    }
    const side = document.getElementById('admin-sidebar');
    if (side) {
        side.innerHTML = `<h2>Admin</h2><nav aria-label="Admin">${ADMIN_LINKS.map((l) =>
            `<a href="${l.href}" class="${l.key === active ? 'active' : ''}" ${l.key === active ? 'aria-current="page"' : ''}>
                <span aria-hidden="true">${l.icon}</span>${l.text}</a>`).join('')}
            <a href="/index.html"><span aria-hidden="true">↩</span>Back to site</a></nav>`;
    }
    return user;
}
