// Admin – Statistics dashboard (Chart.js): weekly average score, ratings per category, top / worst meals.
import { api } from '../api.js';
import { initAdminPage } from '../layout.js';
import { CATEGORY, CATEGORY_ORDER, errorHtml, escapeHtml, fmtScore, parseDate, stars } from '../ui.js';

const content = document.getElementById('content');
if (!(await initAdminPage('stats'))) throw new Error('not admin');

let stats = null;
let charts = [];

try {
    stats = await api('/api/admin/stats', { query: { weeks: 8 } });
    render();
} catch (err) {
    content.innerHTML = errorHtml(err);
}

document.addEventListener('themechange', () => stats && drawCharts());

function css(name) {
    return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
}

function render() {
    const t = stats.totals;
    const tiles = [
        ['Ratings', t.ratings], ['Comments', t.comments], ['Users', t.users],
        ['Active meals', `${t.activeMeals} <span class="muted small">/ ${t.meals}</span>`], ['Menus', t.menus],
    ];
    const rankList = (list) => list.length
        ? `<ol class="rank-list">${list.map((m) => `<li><a href="/meal.html?id=${m.id}">${escapeHtml(m.name)}</a>
            <span style="white-space:nowrap">${stars(m.score.average, 'sm')} ${fmtScore(m.score.average)} <span class="muted small">(${m.score.count})</span></span></li>`).join('')}</ol>`
        : '<p class="muted">Not enough ratings yet.</p>';

    content.innerHTML = `
        <div class="page-head"><h1>Statistics</h1></div>
        <div class="tiles">${tiles.map(([l, v]) => `<div class="tile"><div class="tile-value">${v}</div><div class="tile-label">${l}</div></div>`).join('')}</div>
        <div class="charts">
            <section class="panel"><h2>Average score per week</h2><div class="chart-box"><canvas id="weekly-chart" aria-label="Average score per week" role="img"></canvas></div></section>
            <section class="panel"><h2>Ratings per category</h2><div class="chart-box"><canvas id="category-chart" aria-label="Ratings per category" role="img"></canvas></div></section>
        </div>
        <div class="charts">
            <section class="panel"><h2>🏆 Best rated</h2>${rankList(stats.topMeals)}</section>
            <section class="panel"><h2>👎 Lowest rated</h2>${rankList(stats.worstMeals)}</section>
        </div>`;
    drawCharts();
}

function drawCharts() {
    if (typeof Chart === 'undefined') {
        document.querySelectorAll('.chart-box').forEach((b) => { b.innerHTML = '<p class="muted">Charts could not be loaded (no internet connection to the Chart.js CDN).</p>'; });
        return;
    }
    charts.forEach((c) => c.destroy());
    const text = css('--muted');
    const grid = css('--border');
    const primary = css('--primary');
    Chart.defaults.color = text;
    Chart.defaults.font.family = getComputedStyle(document.body).fontFamily;

    const weeks = stats.weeklyAverages;
    charts = [
        new Chart(document.getElementById('weekly-chart'), {
            type: 'line',
            data: {
                labels: weeks.map((w) => parseDate(w.weekStart).toLocaleDateString('en-GB', { day: '2-digit', month: 'short' })),
                datasets: [{
                    label: 'Average score', data: weeks.map((w) => w.average), borderColor: primary,
                    backgroundColor: primary, tension: 0.3, spanGaps: true, pointRadius: 4,
                }],
            },
            options: {
                maintainAspectRatio: false,
                scales: { y: { min: 1, max: 5, ticks: { stepSize: 1 }, grid: { color: grid } }, x: { grid: { display: false } } },
                plugins: {
                    legend: { display: false },
                    tooltip: { callbacks: { label: (ctx) => `★ ${fmtScore(ctx.raw)} · ${weeks[ctx.dataIndex].count} ratings` } },
                },
            },
        }),
        new Chart(document.getElementById('category-chart'), {
            type: 'bar',
            data: {
                labels: CATEGORY_ORDER.map((c) => CATEGORY[c].label),
                datasets: [{
                    label: 'Ratings',
                    data: CATEGORY_ORDER.map((c) => stats.categories.find((x) => x.category === c)?.count ?? 0),
                    backgroundColor: primary, borderRadius: 6, maxBarThickness: 56,
                }],
            },
            options: {
                maintainAspectRatio: false,
                scales: { y: { beginAtZero: true, grid: { color: grid } }, x: { grid: { display: false } } },
                plugins: {
                    legend: { display: false },
                    tooltip: {
                        callbacks: {
                            label: (ctx) => {
                                const c = stats.categories.find((x) => x.category === CATEGORY_ORDER[ctx.dataIndex]);
                                return `${ctx.raw} ratings · avg ★ ${fmtScore(c?.average)}`;
                            },
                        },
                    },
                },
            },
        }),
    ];
}
