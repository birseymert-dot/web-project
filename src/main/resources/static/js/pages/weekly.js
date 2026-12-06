// Weekly Menu – Monday to Friday: dishes with their scores and the overall day score of each day.
import { api } from '../api.js';
import { initPage } from '../layout.js';
import { CATEGORY, errorHtml, escapeHtml, fmtDate, fmtScore, fmtWeekday, loadingHtml, parseDate, stars, todayIso } from '../ui.js';

const content = document.getElementById('content');
await initPage('weekly');

let weekStart = new URLSearchParams(location.search).get('week') || null;
load(false);

window.addEventListener('popstate', () => {
    weekStart = new URLSearchParams(location.search).get('week') || null;
    load(false);
});

async function load(pushHistory) {
    const grid = document.getElementById('week-grid');
    if (grid) grid.innerHTML = loadingHtml();
    try {
        const week = await api('/api/menus', { query: { weekStart } });
        weekStart = week.weekStart;
        if (pushHistory) history.pushState(null, '', `?week=${week.weekStart}`);
        render(week);
    } catch (err) {
        content.innerHTML = errorHtml(err);
    }
}

function rangeText(week) {
    const opts = { day: '2-digit', month: 'short' };
    const start = parseDate(week.weekStart).toLocaleDateString('en-GB', opts);
    const end = parseDate(week.weekEnd).toLocaleDateString('en-GB', { ...opts, year: 'numeric' });
    return `${start} – ${end}`;
}

function render(week) {
    const today = todayIso();
    const days = week.days.map((day) => {
        const isToday = day.date === today;
        const dishes = day.dishes.length
            ? `<ul class="week-dishes">${day.dishes.map((d) => `
                <li><a href="/meal.html?id=${d.mealId}&menuId=${day.menuId}" title="${escapeHtml(d.name)}">
                    <span aria-hidden="true">${CATEGORY[d.category]?.icon ?? ''}</span>
                    <span class="name">${escapeHtml(d.name)}</span>
                    <span class="score">${d.score.average != null ? '★ ' + fmtScore(d.score.average) : '–'}</span>
                </a></li>`).join('')}</ul>`
            : '<div class="week-empty">No menu</div>';
        const ds = day.dayScore;
        const footer = day.menuId
            ? `<footer><span>Day score</span><span>${ds.average != null
                ? `${stars(ds.average, 'sm')} ${fmtScore(ds.average)} <span class="muted small">(${ds.count})</span>`
                : '<span class="muted small">no ratings</span>'}</span></footer>`
            : '';
        return `<section class="week-day ${isToday ? 'is-today' : ''}" aria-label="${fmtWeekday(day.date)} ${fmtDate(day.date)}">
            <header><strong>${fmtWeekday(day.date)}${isToday ? ' · Today' : ''}</strong><span class="muted small">${fmtDate(day.date).slice(0, 5)}</span></header>
            ${dishes}${footer}</section>`;
    }).join('');

    const rated = week.days.filter((d) => d.dayScore.average != null);
    let best = '';
    if (rated.length > 1) {
        const top = rated.reduce((a, b) => (b.dayScore.average > a.dayScore.average ? b : a));
        best = `<p class="muted">🏆 Best day of this week: <strong>${fmtWeekday(top.date)}</strong> (★ ${fmtScore(top.dayScore.average)})</p>`;
    }

    content.innerHTML = `
        <div class="page-head">
            <h1>Weekly Menu</h1>
            <div class="week-nav">
                <button class="btn btn-outline btn-sm" id="prev-week" type="button">◀ Prev</button>
                <span class="week-range" aria-live="polite">${rangeText(week)}</span>
                <button class="btn btn-outline btn-sm" id="next-week" type="button">Next ▶</button>
                <button class="btn btn-sm" id="this-week" type="button">This week</button>
            </div>
        </div>
        ${best}
        <div class="week-grid" id="week-grid">${days}</div>`;

    document.getElementById('prev-week').onclick = () => { weekStart = week.previousWeekStart; load(true); };
    document.getElementById('next-week').onclick = () => { weekStart = week.nextWeekStart; load(true); };
    document.getElementById('this-week').onclick = () => { weekStart = null; history.pushState(null, '', location.pathname); load(false); };
}
