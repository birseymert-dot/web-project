// Admin – Menu management: pick a date and check the dishes of that day's single menu.
import { api } from '../api.js';
import { initAdminPage } from '../layout.js';
import {
    CATEGORY, CATEGORY_ORDER, errorHtml, escapeHtml, fmtLongDate, fmtScore, parseDate, toIsoDate, toast, todayIso, withBusy,
} from '../ui.js';

const content = document.getElementById('content');
if (!(await initAdminPage('menus'))) throw new Error('not admin');

let meals = [];          // all meals (for the checklist)
let current = null;      // menu loaded for the selected date (null = new)
let rangeStart = addDays(todayIso(), -7);

content.innerHTML = `
    <div class="page-head"><h1>Menus</h1></div>
    <section class="panel menu-editor" aria-labelledby="editor-title">
        <div class="form-row">
            <h2 id="editor-title" style="margin:0">Menu of the day</h2>
            <span id="menu-status"></span>
        </div>
        <div class="toolbar" style="margin:0">
            <div class="field"><label for="menu-date">Date</label>
                <input class="input" type="date" id="menu-date" style="max-width:200px"></div>
            <div class="field"><label for="dish-filter">Filter dishes</label>
                <input class="input" type="search" id="dish-filter" placeholder="Type to filter…"></div>
        </div>
        <div class="dish-groups" id="dish-groups"></div>
        <div class="form-row">
            <span class="muted small" id="selected-count"></span>
            <div class="actions">
                <button class="btn btn-danger-outline" type="button" id="delete-menu" hidden>Delete menu</button>
                <button class="btn btn-success" type="button" id="save-menu">Save menu</button>
            </div>
        </div>
    </section>
    <section style="margin-top:24px">
        <div class="form-row" style="margin-bottom:10px">
            <h2 style="margin:0">Published menus</h2>
            <div class="week-nav">
                <button class="btn btn-outline btn-sm" type="button" id="range-prev">◀ Earlier</button>
                <span class="small muted" id="range-label"></span>
                <button class="btn btn-outline btn-sm" type="button" id="range-next">Later ▶</button>
            </div>
        </div>
        <div id="menu-list"></div>
    </section>`;

const dateInput = document.getElementById('menu-date');
dateInput.value = todayIso();
dateInput.addEventListener('change', () => dateInput.value && loadDate(dateInput.value));
document.getElementById('dish-filter').addEventListener('input', filterDishes);
document.getElementById('save-menu').addEventListener('click', save);
document.getElementById('delete-menu').addEventListener('click', removeMenu);
document.getElementById('range-prev').onclick = () => { rangeStart = addDays(rangeStart, -28); loadList(); };
document.getElementById('range-next').onclick = () => { rangeStart = addDays(rangeStart, 28); loadList(); };

try {
    meals = await api('/api/admin/meals');
    await Promise.all([loadDate(dateInput.value), loadList()]);
} catch (err) {
    content.innerHTML = errorHtml(err);
}

function addDays(iso, days) {
    const d = parseDate(iso);
    d.setDate(d.getDate() + days);
    return toIsoDate(d);
}

async function loadDate(date) {
    const found = await api('/api/admin/menus', { query: { from: date, to: date } });
    current = found[0] ?? null;
    renderChecklist();
}

function renderChecklist() {
    const selected = new Set((current?.meals ?? []).map((m) => m.id));
    const status = document.getElementById('menu-status');
    const ratingCount = current?.dayScore?.count ?? 0;
    status.innerHTML = current
        ? `<span class="chip warn">Editing existing menu · ${fmtLongDate(current.menuDate)}${ratingCount ? ` · ${ratingCount} ratings` : ''}</span>`
        : `<span class="chip success">New menu · ${fmtLongDate(dateInput.value)}</span>`;
    document.getElementById('delete-menu').hidden = !current;

    document.getElementById('dish-groups').innerHTML = CATEGORY_ORDER.map((cat) => {
        // inactive meals are only shown if they are already on this menu
        const list = meals.filter((m) => m.category === cat && (m.active || selected.has(m.id)));
        return `<div class="dish-group" data-category="${cat}">
            <h3><span>${CATEGORY[cat].icon} ${CATEGORY[cat].label}</span><span class="muted small" data-count></span></h3>
            <ul>${list.map((m) => `<li data-name="${escapeHtml(m.name.toLocaleLowerCase('tr'))}"><label>
                <input type="checkbox" value="${m.id}" ${selected.has(m.id) ? 'checked' : ''}>
                <span>${escapeHtml(m.name)}${m.active ? '' : ' <span class="muted small">(inactive)</span>'}</span>
                ${m.score.average != null ? `<span class="muted small" style="margin-left:auto">★ ${fmtScore(m.score.average)}</span>` : ''}
            </label></li>`).join('') || '<li class="muted small" style="padding:6px 10px">No meals</li>'}</ul></div>`;
    }).join('');

    document.querySelectorAll('#dish-groups input').forEach((c) => c.addEventListener('change', updateCounts));
    filterDishes();
    updateCounts();
}

function filterDishes() {
    const q = document.getElementById('dish-filter').value.trim().toLocaleLowerCase('tr');
    document.querySelectorAll('#dish-groups li[data-name]').forEach((li) => {
        li.hidden = q && !li.dataset.name.includes(q) && !li.querySelector('input').checked;
    });
}

function selectedIds() {
    return [...document.querySelectorAll('#dish-groups input:checked')].map((c) => Number(c.value));
}

function updateCounts() {
    document.querySelectorAll('.dish-group').forEach((g) => {
        const n = g.querySelectorAll('input:checked').length;
        g.querySelector('[data-count]').textContent = n ? `${n} selected` : '';
    });
    const total = selectedIds().length;
    document.getElementById('selected-count').textContent = `${total} dish${total === 1 ? '' : 'es'} selected (usually one soup, main, side and dessert)`;
}

async function save(e) {
    const mealIds = selectedIds();
    if (!dateInput.value) { toast('Choose a date', 'error'); return; }
    if (!mealIds.length) { toast('Select at least one dish', 'error'); return; }
    const body = { menuDate: dateInput.value, mealIds };
    await withBusy(e.currentTarget, async () => {
        try {
            current = current
                ? await api(`/api/admin/menus/${current.id}`, { method: 'PUT', body })
                : await api('/api/admin/menus', { method: 'POST', body });
            toast(`Menu of ${fmtLongDate(current.menuDate)} saved`);
            renderChecklist();
            loadList();
        } catch (err) {
            toast(err.message, 'error', 5000);
        }
    }, 'Saving…');
}

async function removeMenu() {
    if (!current || !confirm(`Delete the menu of ${fmtLongDate(current.menuDate)}?`)) return;
    try {
        await api(`/api/admin/menus/${current.id}`, { method: 'DELETE' });
        toast('Menu deleted', 'info');
        current = null;
        renderChecklist();
        loadList();
    } catch (err) {
        toast(err.message, 'error', 5000);
    }
}

async function loadList() {
    const to = addDays(rangeStart, 27);
    document.getElementById('range-label').textContent = `${fmtLongDate(rangeStart)} – ${fmtLongDate(to)}`;
    const box = document.getElementById('menu-list');
    try {
        const menus = await api('/api/admin/menus', { query: { from: rangeStart, to } });
        if (!menus.length) {
            box.innerHTML = '<p class="muted">No menus in this period.</p>';
            return;
        }
        const today = todayIso();
        box.innerHTML = `<div class="table-wrap"><table class="table">
            <thead><tr><th scope="col">Date</th><th scope="col">Dishes</th><th scope="col" class="num">Day score</th><th scope="col" class="num">Action</th></tr></thead>
            <tbody>${menus.map((m) => `<tr>
                <td style="white-space:nowrap"><strong>${fmtLongDate(m.menuDate)}</strong>${m.menuDate === today ? ' <span class="chip success">Today</span>' : ''}</td>
                <td class="menu-dishes">${m.meals.map((d) => `${CATEGORY[d.category]?.icon ?? ''} ${escapeHtml(d.name)}`).join(' · ') || '<span class="muted">empty</span>'}</td>
                <td class="num">${m.dayScore.average != null ? `★ ${fmtScore(m.dayScore.average)} <span class="muted small">(${m.dayScore.count})</span>` : '–'}</td>
                <td><div class="row-actions"><button class="btn-link" type="button" data-date="${m.menuDate}">Edit</button></div></td>
            </tr>`).join('')}</tbody></table></div>`;
        box.querySelectorAll('[data-date]').forEach((b) => b.addEventListener('click', async () => {
            dateInput.value = b.dataset.date;
            await loadDate(b.dataset.date);
            window.scrollTo({ top: 0, behavior: 'smooth' });
        }));
    } catch (err) {
        box.innerHTML = errorHtml(err);
    }
}
