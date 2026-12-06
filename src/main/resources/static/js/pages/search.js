// Search & filter meals by name, category and allergens.
import { api } from '../api.js';
import { initPage } from '../layout.js';
import { ALLERGEN, CATEGORY, CATEGORY_ORDER, debounce, emptyState, errorHtml, escapeHtml, loadingHtml, mealCard } from '../ui.js';

const content = document.getElementById('content');
await initPage('search');

const params = new URLSearchParams(location.search);
const excluded = (params.get('free') || '').split(',').filter(Boolean);

content.innerHTML = `
    <div class="page-head"><h1>Search Meals</h1></div>
    <form class="panel filters" id="search-form" role="search" onsubmit="return false">
        <div class="field">
            <label for="q">Meal name</label>
            <input class="input" id="q" name="q" type="search" placeholder="e.g. çorba, köfte, pilav…" value="${escapeHtml(params.get('q') || '')}">
        </div>
        <div class="field">
            <label for="category">Category</label>
            <select class="input" id="category" name="category">
                <option value="">All categories</option>
                ${CATEGORY_ORDER.map((c) => `<option value="${c}" ${params.get('category') === c ? 'selected' : ''}>${CATEGORY[c].icon} ${CATEGORY[c].label}</option>`).join('')}
            </select>
        </div>
        <fieldset class="allergen-filter" style="border:none;padding:0;margin:0">
            <legend class="label" style="float:left;margin-right:8px">Free from:</legend>
            ${Object.entries(ALLERGEN).map(([key, label]) => `
                <label class="checkbox"><input type="checkbox" name="free" value="${key}" ${excluded.includes(key) ? 'checked' : ''}> ${label}</label>`).join('')}
        </fieldset>
    </form>
    <p class="result-count" id="result-count" aria-live="polite"></p>
    <div id="results">${loadingHtml()}</div>`;

const form = document.getElementById('search-form');
const results = document.getElementById('results');
const count = document.getElementById('result-count');
let requestNo = 0;

async function search() {
    const q = form.q.value.trim();
    const category = form.category.value;
    const free = [...form.querySelectorAll('input[name=free]:checked')].map((c) => c.value);

    const url = new URLSearchParams();
    if (q) url.set('q', q);
    if (category) url.set('category', category);
    if (free.length) url.set('free', free.join(','));
    history.replaceState(null, '', url.toString() ? `?${url}` : location.pathname);

    const my = ++requestNo;
    try {
        const meals = await api('/api/meals', { query: { search: q, category, excludeAllergens: free } });
        if (my !== requestNo) return;
        count.textContent = `${meals.length} meal${meals.length === 1 ? '' : 's'} found`;
        results.innerHTML = meals.length
            ? `<div class="meal-grid">${meals.map((m) => mealCard(m)).join('')}</div>`
            : emptyState('🔎', 'No meals found', 'Try another name or remove some filters.');
    } catch (err) {
        results.innerHTML = errorHtml(err);
    }
}

form.q.addEventListener('input', debounce(search, 250));
form.addEventListener('change', search);
search();
