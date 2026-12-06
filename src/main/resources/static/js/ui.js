// MealScore – reusable UI components (meal card, stars, day score badge, distribution bars,
// star-rating input, toast notifications, autocomplete box) and formatting helpers.

// ---------- text & formatting ----------

/** Escapes user text before putting it into HTML (prevents XSS in comments, names, ...). */
export function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, (c) => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
    })[c]);
}

export const CATEGORY = {
    SOUP: { label: 'Soup', icon: '🍲' },
    MAIN: { label: 'Main dish', icon: '🍛' },
    SIDE: { label: 'Side dish', icon: '🥗' },
    DESSERT: { label: 'Dessert', icon: '🍮' },
};
export const CATEGORY_ORDER = ['SOUP', 'MAIN', 'SIDE', 'DESSERT'];

export const ALLERGEN = { GLUTEN: 'Gluten', LACTOSE: 'Lactose', NUTS: 'Nuts' };

export function categoryLabel(cat) {
    return CATEGORY[cat]?.label ?? cat;
}

/** "2026-12-01" -> Date (local time, no time zone shift) */
export function parseDate(iso) {
    const [y, m, d] = iso.split('-').map(Number);
    return new Date(y, m - 1, d);
}

/** Date -> "2026-12-01" */
export function toIsoDate(date) {
    const pad = (n) => String(n).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function todayIso() {
    return toIsoDate(new Date());
}

/** "2026-12-01" -> "01.12.2026" */
export function fmtDate(iso) {
    if (!iso) return '';
    const [y, m, d] = iso.slice(0, 10).split('-');
    return `${d}.${m}.${y}`;
}

/** "2026-12-01" -> "Mon 01 Dec" */
export function fmtLongDate(iso) {
    return parseDate(iso).toLocaleDateString('en-GB', { weekday: 'short', day: '2-digit', month: 'short' });
}

/** "2026-12-01" -> "Mon" */
export function fmtWeekday(iso) {
    return parseDate(iso).toLocaleDateString('en-GB', { weekday: 'short' });
}

export function fmtScore(avg) {
    return avg == null ? '–' : Number(avg).toFixed(1);
}

export function plural(n, word) {
    return `${n} ${word}${n === 1 ? '' : 's'}`;
}

export function debounce(fn, delay = 250) {
    let timer;
    return (...args) => {
        clearTimeout(timer);
        timer = setTimeout(() => fn(...args), delay);
    };
}

// ---------- small HTML components ----------

/** Read-only stars with partial fill, e.g. 3.6 -> 3.6 of 5 stars coloured. */
export function stars(avg, size = '') {
    const value = avg == null ? 0 : Math.max(0, Math.min(5, Number(avg)));
    const label = avg == null ? 'No ratings yet' : `${value.toFixed(1)} out of 5 stars`;
    return `<span class="stars ${size}" style="--rating:${value}" role="img" aria-label="${label}"></span>`;
}

/** Stars + average + (count) */
export function scoreLine(score, size = 'sm') {
    if (!score || score.average == null) {
        return `<span class="score-line">${stars(null, size)}<span class="muted small">No ratings yet</span></span>`;
    }
    return `<span class="score-line">${stars(score.average, size)}<strong>${fmtScore(score.average)}</strong>`
        + `<span class="muted small">(${score.count})</span></span>`;
}

/** Meal photo, or a coloured placeholder with the category icon when there is no image. */
export function mealImage(meal, extraClass = '') {
    const icon = CATEGORY[meal.category]?.icon ?? '🍽️';
    const placeholder = `<div class="meal-img placeholder cat-${escapeHtml(meal.category)} ${extraClass}" aria-hidden="true">${icon}</div>`;
    if (!meal.imageUrl) return placeholder;
    // if the image cannot be loaded, show the placeholder instead
    return `<img class="meal-img ${extraClass}" src="${escapeHtml(meal.imageUrl)}" alt="${escapeHtml(meal.name)}" loading="lazy"
        onerror="this.outerHTML=this.dataset.fallback" data-fallback="${escapeHtml(placeholder)}">`;
}

export function allergenChips(allergens) {
    if (!allergens || !allergens.length) return '';
    return `<span class="chips">${allergens.map((a) => `<span class="chip allergen" title="Contains ${escapeHtml(ALLERGEN[a] ?? a)}">⚠ ${escapeHtml(ALLERGEN[a] ?? a)}</span>`).join('')}</span>`;
}

/**
 * Reusable meal card used on Today, Search and Top pages.
 * @param {object} meal  needs id (or mealId), name, category, calories, imageUrl
 * @param {{href?: string, score?: object, footer?: string, rank?: number}} opts
 */
export function mealCard(meal, { href, score, footer = '', rank } = {}) {
    const id = meal.id ?? meal.mealId;
    const link = href ?? `/meal.html?id=${id}`;
    const kcal = meal.calories != null ? ` · ${meal.calories} kcal` : '';
    return `
    <a class="meal-card ${meal.active === false ? 'inactive' : ''}" href="${escapeHtml(link)}">
        ${rank ? `<span class="rank-badge">#${rank}</span>` : ''}
        ${mealImage(meal)}
        <div class="meal-card-body">
            <h3 class="meal-card-title">${escapeHtml(meal.name)}</h3>
            <div class="meal-card-meta">${escapeHtml(categoryLabel(meal.category))}${kcal}</div>
            <div>${scoreLine(score ?? meal.score)}</div>
            ${meal.allergens?.length ? `<div>${allergenChips(meal.allergens)}</div>` : ''}
            ${footer ? `<div class="meal-card-footer">${footer}</div>` : ''}
        </div>
    </a>`;
}

/** Overall day score (stars, number and rating count). */
export function dayScoreBadge(score, { label = 'Day score', suffix = 'ratings' } = {}) {
    if (!score || score.average == null) {
        return `<div class="day-score" id="day-score"><span class="label">${escapeHtml(label)}</span>
            ${stars(null, 'lg')}<span class="muted">No ratings yet – be the first to rate!</span></div>`;
    }
    return `<div class="day-score" id="day-score"><span class="label">${escapeHtml(label)}</span>
        ${stars(score.average, 'lg')}<span class="value">${fmtScore(score.average)}</span>
        <span class="muted">from ${plural(score.count, 'rating').replace('ratings', suffix)}</span></div>`;
}

/** Horizontal bars: how many 5, 4, 3, 2, 1 star ratings. */
export function distributionBars(distribution) {
    const counts = [5, 4, 3, 2, 1].map((s) => Number(distribution?.[s] ?? 0));
    const max = Math.max(1, ...counts);
    return `<div class="dist">${[5, 4, 3, 2, 1].map((star, i) => `
        <div class="dist-row">
            <span class="dist-label">${star} ★</span>
            <div class="dist-track" role="img" aria-label="${counts[i]} ratings with ${star} stars">
                <div class="dist-fill" style="width:${(counts[i] / max) * 100}%"></div>
            </div>
            <span class="dist-count">${counts[i]}</span>
        </div>`).join('')}</div>`;
}

export function emptyState(icon, title, text = '', action = '') {
    return `<div class="empty"><div class="icon" aria-hidden="true">${icon}</div><h2>${escapeHtml(title)}</h2>
        ${text ? `<p class="muted">${escapeHtml(text)}</p>` : ''}${action}</div>`;
}

export function loadingHtml() {
    return '<div class="loading" role="status" aria-label="Loading"><div class="spinner"></div></div>';
}

export function errorHtml(err) {
    return `<div class="error-box" role="alert">⚠ ${escapeHtml(err?.message || 'Something went wrong')}</div>`;
}

// ---------- toast notifications ----------

export function toast(message, type = 'success', duration = 3200) {
    let root = document.getElementById('toast-root');
    if (!root) {
        root = document.createElement('div');
        root.id = 'toast-root';
        document.body.append(root);
    }
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.setAttribute('role', type === 'error' ? 'alert' : 'status');
    el.textContent = message;
    root.append(el);
    setTimeout(() => {
        el.classList.add('hide');
        setTimeout(() => el.remove(), 300);
    }, duration);
}

// ---------- form helpers ----------

/** Shows server-side validation errors ({field: message}) under the matching inputs. */
export function showFieldErrors(form, fieldErrors) {
    form.querySelectorAll('.field-error').forEach((el) => { el.textContent = ''; });
    form.querySelectorAll('.invalid').forEach((el) => el.classList.remove('invalid'));
    if (!fieldErrors) return;
    for (const [field, message] of Object.entries(fieldErrors)) {
        const input = form.elements[field];
        const target = form.querySelector(`[data-error-for="${field}"]`);
        if (input?.classList) input.classList.add('invalid');
        if (target) target.textContent = message;
    }
}

/** Disables a button while an async action runs. */
export async function withBusy(button, fn, busyText) {
    const old = button.textContent;
    button.disabled = true;
    if (busyText) button.textContent = busyText;
    try {
        return await fn();
    } finally {
        button.disabled = false;
        button.textContent = old;
    }
}

// ---------- star rating input ----------

const STAR_LABELS = ['Select a rating', 'Bad', 'Poor', 'OK', 'Good', 'Excellent'];

/**
 * Clickable 5-star input with hover preview and keyboard support (arrow keys, Home/End).
 * Usage: const input = new StarInput(container, { value: 4, onChange: v => ... }); input.value
 */
export class StarInput {
    constructor(container, { value = 0, onChange, label = 'Your rating' } = {}) {
        this.value = value;
        this.onChange = onChange;
        this.root = document.createElement('div');
        this.root.className = 'star-input';
        this.root.setAttribute('role', 'radiogroup');
        this.root.setAttribute('aria-label', label);
        this.buttons = [1, 2, 3, 4, 5].map((n) => {
            const b = document.createElement('button');
            b.type = 'button';
            b.className = 'star-btn';
            b.textContent = '★';
            b.setAttribute('role', 'radio');
            b.setAttribute('aria-label', `${n} star${n > 1 ? 's' : ''} – ${STAR_LABELS[n]}`);
            b.addEventListener('click', () => this.set(n, true));
            b.addEventListener('mouseenter', () => this.render(n));
            b.addEventListener('focus', () => this.render(this.value));
            b.addEventListener('keydown', (e) => this.onKey(e));
            this.root.append(b);
            return b;
        });
        this.root.addEventListener('mouseleave', () => this.render());
        this.hint = document.createElement('span');
        this.hint.className = 'star-hint';
        this.hint.setAttribute('aria-hidden', 'true');
        const wrap = document.createElement('div');
        wrap.append(this.root, this.hint);
        container.replaceChildren(wrap);
        this.render();
    }

    render(shown = this.value) {
        this.buttons.forEach((b, i) => {
            b.classList.toggle('on', i < shown);
            b.setAttribute('aria-checked', String(i + 1 === this.value));
            b.tabIndex = (this.value ? i + 1 === this.value : i === 0) ? 0 : -1;
        });
        this.hint.textContent = STAR_LABELS[shown] ?? '';
    }

    set(n, fromUser = false) {
        this.value = n;
        this.render();
        if (fromUser && this.onChange) this.onChange(n);
    }

    onKey(e) {
        let next = null;
        if (e.key === 'ArrowRight' || e.key === 'ArrowUp') next = Math.min(5, (this.value || 0) + 1);
        else if (e.key === 'ArrowLeft' || e.key === 'ArrowDown') next = Math.max(1, (this.value || 2) - 1);
        else if (e.key === 'Home') next = 1;
        else if (e.key === 'End') next = 5;
        if (next) {
            e.preventDefault();
            this.set(next, true);
            this.buttons[next - 1].focus();
        }
    }
}

// ---------- autocomplete ----------

let acCounter = 0;

/**
 * Turns an <input> into an autocomplete box. The input's parent must have class "ac-wrap".
 * @param {HTMLInputElement} input
 * @param {{search: (q: string) => Promise<any[]>, renderItem: (item: any, q: string) => string,
 *          onSelect: (item: any) => void, minLength?: number, delay?: number, emptyText?: string}} opts
 */
export function attachAutocomplete(input, { search, renderItem, onSelect, minLength = 2, delay = 250, emptyText = 'No matches' }) {
    const listId = `ac-list-${++acCounter}`;
    const list = document.createElement('ul');
    list.className = 'ac-list';
    list.id = listId;
    list.setAttribute('role', 'listbox');
    list.hidden = true;
    input.after(list);
    input.setAttribute('role', 'combobox');
    input.setAttribute('aria-autocomplete', 'list');
    input.setAttribute('aria-expanded', 'false');
    input.setAttribute('aria-controls', listId);
    input.setAttribute('autocomplete', 'off');

    let items = [];
    let active = -1;
    let requestNo = 0;
    let lastQuery = '';

    const close = () => {
        list.hidden = true;
        input.setAttribute('aria-expanded', 'false');
        input.removeAttribute('aria-activedescendant');
        active = -1;
    };

    const render = () => {
        if (!items.length) {
            list.innerHTML = `<li class="ac-empty">${escapeHtml(emptyText)}</li>`;
        } else {
            list.innerHTML = items.map((item, i) =>
                `<li class="ac-item" role="option" id="${listId}-${i}" aria-selected="${i === active}" data-index="${i}">${renderItem(item, lastQuery)}</li>`).join('');
        }
        list.hidden = false;
        input.setAttribute('aria-expanded', 'true');
        if (active >= 0) {
            input.setAttribute('aria-activedescendant', `${listId}-${active}`);
            document.getElementById(`${listId}-${active}`)?.scrollIntoView({ block: 'nearest' });
        }
    };

    const select = (i) => {
        if (items[i]) onSelect(items[i]);
        close();
    };

    const run = debounce(async () => {
        const q = input.value.trim();
        if (q.length < minLength) { close(); return; }
        const my = ++requestNo;
        try {
            const result = await search(q);
            if (my !== requestNo) return;   // a newer request was started
            items = result || [];
            lastQuery = q;
            active = items.length ? 0 : -1;
            render();
        } catch {
            close();
        }
    }, delay);

    input.addEventListener('input', run);
    input.addEventListener('keydown', (e) => {
        if (list.hidden) return;
        if (e.key === 'ArrowDown') { e.preventDefault(); active = Math.min(items.length - 1, active + 1); render(); }
        else if (e.key === 'ArrowUp') { e.preventDefault(); active = Math.max(0, active - 1); render(); }
        else if (e.key === 'Enter' && active >= 0) { e.preventDefault(); select(active); }
        else if (e.key === 'Escape') { close(); }
    });
    input.addEventListener('blur', () => setTimeout(close, 150));
    list.addEventListener('mousedown', (e) => {
        const li = e.target.closest('.ac-item');
        if (li) { e.preventDefault(); select(Number(li.dataset.index)); }
    });
    return { close };
}

/** Highlights the matching part of a name (Turkish letters ignored), returns safe HTML. */
export function highlight(text, query) {
    const fold = (s) => s.replace(/[çÇ]/g, 'c').replace(/[ğĞ]/g, 'g').replace(/[ıİI]/g, 'i')
        .replace(/[öÖ]/g, 'o').replace(/[şŞ]/g, 's').replace(/[üÜ]/g, 'u').toLowerCase();
    const idx = fold(text).indexOf(fold(query));
    if (!query || idx < 0) return escapeHtml(text);
    return escapeHtml(text.slice(0, idx)) + '<mark>' + escapeHtml(text.slice(idx, idx + query.length)) + '</mark>'
        + escapeHtml(text.slice(idx + query.length));
}
