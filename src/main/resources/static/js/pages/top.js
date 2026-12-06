// Top / Worst Meals – rankings of the highest and lowest rated meals (min. 3 ratings).
import { api } from '../api.js';
import { initPage } from '../layout.js';
import { emptyState, errorHtml, mealCard } from '../ui.js';

const content = document.getElementById('content');
await initPage('top');

try {
    const [top, worst] = await Promise.all([
        api('/api/meals/top', { query: { limit: 8 } }),
        api('/api/meals/worst', { query: { limit: 8 } }),
    ]);
    const list = (meals) => meals.length
        ? `<div class="meal-grid">${meals.map((m, i) => mealCard(m, { rank: i + 1 })).join('')}</div>`
        : emptyState('📊', 'Not enough ratings yet', 'Meals need at least 3 ratings to be listed.');
    content.innerHTML = `
        <div class="page-head"><h1>Top Meals</h1></div>
        <p class="muted">Rankings by average score. Only meals with at least 3 ratings are listed.</p>
        <section class="stack"><h2>🏆 Best rated</h2>${list(top)}</section>
        <section class="stack" style="margin-top:32px"><h2>👎 Lowest rated</h2>${list(worst)}</section>`;
} catch (err) {
    content.innerHTML = errorHtml(err);
}
