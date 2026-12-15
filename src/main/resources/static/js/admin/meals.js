// Admin – Meal management: list, create / edit with Turkish catalog autocomplete and
// TheMealDB search, delete (or deactivate when the meal has ratings).
import { api } from '../api.js';
import { initAdminPage } from '../layout.js';
import {
    ALLERGEN, CATEGORY, CATEGORY_ORDER, attachAutocomplete, categoryLabel, debounce, emptyState, errorHtml,
    escapeHtml, fmtScore, highlight, showFieldErrors, toast, withBusy,
} from '../ui.js';

const content = document.getElementById('content');
if (!(await initAdminPage('meals'))) throw new Error('not admin');

let meals = [];
let filter = { q: '', category: '', status: '' };

content.innerHTML = `
    <div class="page-head"><h1>Meals</h1><button class="btn btn-success" id="new-meal" type="button">+ New meal</button></div>
    <div class="toolbar">
        <input class="input" id="filter-q" type="search" placeholder="Search meals…" aria-label="Search meals">
        <select class="input" id="filter-category" aria-label="Category" style="max-width:180px">
            <option value="">All categories</option>
            ${CATEGORY_ORDER.map((c) => `<option value="${c}">${CATEGORY[c].label}</option>`).join('')}
        </select>
        <select class="input" id="filter-status" aria-label="Status" style="max-width:150px">
            <option value="">All</option><option value="active">Active</option><option value="inactive">Inactive</option>
        </select>
        <span class="muted small" id="meal-count"></span>
    </div>
    <div id="table"></div>
    ${dialogHtml()}`;

const dialog = document.getElementById('meal-dialog');
const form = document.getElementById('meal-form');
let editing = null;

document.getElementById('new-meal').addEventListener('click', () => openForm(null));
document.getElementById('filter-q').addEventListener('input', debounce((e) => { filter.q = e.target.value; renderTable(); }, 150));
document.getElementById('filter-category').addEventListener('change', (e) => { filter.category = e.target.value; renderTable(); });
document.getElementById('filter-status').addEventListener('change', (e) => { filter.status = e.target.value; renderTable(); });
setupForm();
await loadMeals();

async function loadMeals() {
    try {
        meals = await api('/api/admin/meals');
        renderTable();
    } catch (err) {
        document.getElementById('table').innerHTML = errorHtml(err);
    }
}

function fold(s) {
    return s.replace(/[çÇ]/g, 'c').replace(/[ğĞ]/g, 'g').replace(/[ıİI]/g, 'i').replace(/[öÖ]/g, 'o')
        .replace(/[şŞ]/g, 's').replace(/[üÜ]/g, 'u').toLowerCase();
}

function renderTable() {
    const q = fold(filter.q.trim());
    const list = meals.filter((m) => (!q || fold(m.name).includes(q))
        && (!filter.category || m.category === filter.category)
        && (!filter.status || (filter.status === 'active') === m.active));
    document.getElementById('meal-count').textContent = `${list.length} of ${meals.length} meals`;
    const box = document.getElementById('table');
    if (!list.length) {
        box.innerHTML = emptyState('🍽️', 'No meals found');
        return;
    }
    box.innerHTML = `<div class="table-wrap"><table class="table">
        <thead><tr><th scope="col">Name</th><th scope="col">Type</th><th scope="col" class="num">kcal</th>
            <th scope="col" class="num">Avg</th><th scope="col">Status</th><th scope="col" class="num">Action</th></tr></thead>
        <tbody>${list.map((m) => `<tr>
            <td><a href="/meal.html?id=${m.id}"><strong>${escapeHtml(m.name)}</strong></a>
                ${m.allergens.length ? `<div class="muted small">⚠ ${m.allergens.map((a) => ALLERGEN[a]).join(', ')}</div>` : ''}</td>
            <td>${escapeHtml(categoryLabel(m.category))}</td>
            <td class="num">${m.calories ?? '–'}</td>
            <td class="num">${m.score.average != null ? `★ ${fmtScore(m.score.average)} <span class="muted small">(${m.score.count})</span>` : '<span class="muted">–</span>'}</td>
            <td>${m.active ? '<span class="chip success">Active</span>' : '<span class="chip">Inactive</span>'}</td>
            <td><div class="row-actions">
                <button class="btn-link" type="button" data-edit="${m.id}">Edit</button>
                ${m.active ? `<button class="btn-link danger" type="button" data-delete="${m.id}">Delete</button>` : ''}
            </div></td></tr>`).join('')}</tbody></table></div>`;

    box.querySelectorAll('[data-edit]').forEach((b) => b.addEventListener('click', () => openForm(meals.find((m) => m.id === Number(b.dataset.edit)))));
    box.querySelectorAll('[data-delete]').forEach((b) => b.addEventListener('click', () => removeMeal(meals.find((m) => m.id === Number(b.dataset.delete)))));
}

async function removeMeal(meal) {
    const msg = meal.score.count
        ? `"${meal.name}" has ${meal.score.count} ratings. It will be deactivated (hidden from new menus) so the rating history is kept. Continue?`
        : `Delete "${meal.name}"? This cannot be undone.`;
    if (!confirm(msg)) return;
    try {
        const res = await api(`/api/admin/meals/${meal.id}`, { method: 'DELETE' });
        toast(res.message, 'info');
        await loadMeals();
    } catch (err) {
        toast(err.message, 'error');
    }
}

// ---------------------------------------------------------------- form dialog

function dialogHtml() {
    return `
    <dialog class="modal" id="meal-dialog" aria-labelledby="dialog-title">
        <form id="meal-form" novalidate>
            <div class="modal-head"><h2 id="dialog-title">Add New Meal</h2>
                <button class="close-btn" type="button" id="dialog-close" aria-label="Close">×</button></div>
            <div class="modal-body">
                <div class="catalog-box" id="catalog-box">
                    <label class="label" for="catalog-search">Search Turkish meal catalog</label>
                    <div class="ac-wrap" style="margin-top:6px">
                        <input class="input" id="catalog-search" type="search" placeholder="e.g. merc, köfte, pilav…">
                    </div>
                    <p class="muted small" style="margin:8px 0 0">Choosing a dish fills name, category and calories.
                        When the catalog has no match, TheMealDB is searched automatically
                        (<button class="btn-link small" type="button" id="external-btn">search TheMealDB now</button>).</p>
                    <div class="external-results" id="external-results"></div>
                </div>
                <div class="alert" id="form-error" role="alert"></div>
                <div class="form-grid">
                    <div class="field">
                        <label for="name">Name</label>
                        <input class="input" id="name" name="name" maxlength="120" required>
                        <span class="field-error" data-error-for="name"></span>
                    </div>
                    <div class="two-col">
                        <div class="field">
                            <label for="category">Category</label>
                            <select class="input" id="category" name="category" required>
                                ${CATEGORY_ORDER.map((c) => `<option value="${c}">${CATEGORY[c].label}</option>`).join('')}
                            </select>
                        </div>
                        <div class="field">
                            <label for="calories">Calories (kcal)</label>
                            <input class="input" id="calories" name="calories" type="number" min="0" max="5000">
                            <span class="field-error" data-error-for="calories"></span>
                        </div>
                    </div>
                    <div class="field">
                        <label for="imageUrl">Image URL</label>
                        <div style="display:flex;gap:10px;align-items:center">
                            <input class="input" id="imageUrl" name="imageUrl" maxlength="255" placeholder="https://…">
                            <img class="img-preview" id="img-preview" alt="Preview" hidden>
                        </div>
                        <span class="field-error" data-error-for="imageUrl"></span>
                    </div>
                    <div class="field">
                        <label for="description">Description</label>
                        <textarea class="input" id="description" name="description" maxlength="500"></textarea>
                        <span class="field-error" data-error-for="description"></span>
                    </div>
                    <fieldset style="border:none;padding:0;margin:0">
                        <legend class="label">Allergens</legend>
                        <div class="actions" style="margin-top:6px">
                            ${Object.entries(ALLERGEN).map(([k, l]) => `<label class="checkbox"><input type="checkbox" name="allergens" value="${k}"> ${l}</label>`).join('')}
                        </div>
                    </fieldset>
                    <label class="checkbox" id="active-wrap"><input type="checkbox" name="active" checked> Active (can be added to menus)</label>
                </div>
            </div>
            <div class="modal-foot">
                <button class="btn btn-outline" type="button" id="dialog-cancel">Cancel</button>
                <button class="btn btn-success" type="submit" id="save-btn">Save</button>
            </div>
        </form>
    </dialog>`;
}

function setupForm() {
    document.getElementById('dialog-close').onclick = () => dialog.close();
    document.getElementById('dialog-cancel').onclick = () => dialog.close();

    const preview = document.getElementById('img-preview');
    const updatePreview = () => {
        const url = form.imageUrl.value.trim();
        preview.hidden = !/^(https?:\/\/|\/)/.test(url);
        if (!preview.hidden) preview.src = url;
    };
    preview.onerror = () => { preview.hidden = true; };
    form.imageUrl.addEventListener('input', debounce(updatePreview, 300));

    // Turkish catalog autocomplete. If the catalog has no match, TheMealDB is searched automatically.
    attachAutocomplete(document.getElementById('catalog-search'), {
        search: async (q) => {
            const suggestions = await api('/api/admin/catalog/search', { query: { q, limit: 10 } });
            if (!suggestions.length && q.length >= 3) {
                searchExternal(q);
            } else {
                document.getElementById('external-results').innerHTML = '';
            }
            return suggestions;
        },
        renderItem: (item, q) => `<span>${highlight(item.name, q)}</span><span class="muted small">${categoryLabel(item.category)}${item.calories != null ? ` · ${item.calories} kcal` : ''}</span>`,
        onSelect: (item) => {
            form.name.value = item.name;
            form.category.value = item.category;
            form.calories.value = item.calories ?? '';
            document.getElementById('catalog-search').value = item.name;
            form.name.focus();
        },
        emptyText: 'No match in the Turkish catalog – showing results from TheMealDB below',
    });

    // TheMealDB (through our backend): runs automatically when the catalog has no match,
    // or when the admin clicks "Search TheMealDB".
    let externalRequestNo = 0;
    async function searchExternal(q) {
        const box = document.getElementById('external-results');
        const my = ++externalRequestNo;
        box.innerHTML = `<p class="muted small">Searching TheMealDB for “${escapeHtml(q)}”…</p>`;
        try {
            const results = await api('/api/admin/external-meals', { query: { q } });
            if (my !== externalRequestNo) return;   // a newer search was started
            if (!results.length) {
                box.innerHTML = `<p class="muted small">No results on TheMealDB for “${escapeHtml(q)}”. You can fill in the form by hand.</p>`;
                return;
            }
            box.innerHTML = `<p class="label" style="margin:0">Results from TheMealDB</p>` + results.map((m, i) => `<div class="external-item">
                <img src="${escapeHtml(m.imageUrl ?? '')}" alt="" loading="lazy">
                <div><strong>${escapeHtml(m.name)}</strong><div class="muted small">${escapeHtml(m.originalCategory ?? '')} · ${escapeHtml(m.area ?? '')}</div></div>
                <button class="btn btn-sm btn-outline" type="button" data-use="${i}">Use</button></div>`).join('');
            box.querySelectorAll('[data-use]').forEach((b) => b.addEventListener('click', () => {
                const m = results[Number(b.dataset.use)];
                form.name.value = m.name;
                form.category.value = m.category;
                form.imageUrl.value = m.imageUrl ?? '';
                form.description.value = (m.description ?? '').slice(0, 500);
                updatePreview();
                box.innerHTML = '';
                toast('Filled from TheMealDB – you can edit the name before saving', 'info');
                form.name.focus();
            }));
        } catch (err) {
            if (my === externalRequestNo) {
                box.innerHTML = `<p class="field-error">${escapeHtml(err.message)}</p>`;
            }
        }
    }

    document.getElementById('external-btn').addEventListener('click', async (e) => {
        const q = document.getElementById('catalog-search').value.trim() || form.name.value.trim();
        if (q.length < 2) {
            toast('Type a meal name first (min. 2 characters)', 'error');
            return;
        }
        await withBusy(e.currentTarget, () => searchExternal(q), 'Searching…');
    });

    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        const errorBox = document.getElementById('form-error');
        errorBox.textContent = '';
        const body = {
            name: form.name.value.trim(),
            category: form.category.value,
            calories: form.calories.value === '' ? null : Number(form.calories.value),
            imageUrl: form.imageUrl.value.trim(),
            description: form.description.value.trim(),
            allergens: [...form.querySelectorAll('input[name=allergens]:checked')].map((c) => c.value),
            active: form.active.checked,
        };
        const errors = {};
        if (!body.name) errors.name = 'Name is required';
        if (body.calories != null && (body.calories < 0 || !Number.isFinite(body.calories))) errors.calories = 'Calories cannot be negative';
        if (body.imageUrl && !/^(https?:\/\/|\/)/.test(body.imageUrl)) errors.imageUrl = 'Image URL must start with http://, https:// or /';
        showFieldErrors(form, errors);
        if (Object.keys(errors).length) return;

        await withBusy(document.getElementById('save-btn'), async () => {
            try {
                if (editing) {
                    await api(`/api/admin/meals/${editing.id}`, { method: 'PUT', body });
                    toast(`"${body.name}" was updated`);
                } else {
                    await api('/api/admin/meals', { method: 'POST', body });
                    toast(`"${body.name}" was added`);
                }
                dialog.close();
                await loadMeals();
            } catch (err) {
                showFieldErrors(form, err.fieldErrors);
                errorBox.textContent = err.message;
            }
        }, 'Saving…');
    });
}

async function openForm(meal) {
    editing = meal;
    form.reset();
    showFieldErrors(form, null);
    document.getElementById('form-error').textContent = '';
    document.getElementById('external-results').innerHTML = '';
    document.getElementById('catalog-search').value = '';
    document.getElementById('dialog-title').textContent = meal ? `Edit ${meal.name}` : 'Add New Meal';
    document.getElementById('active-wrap').hidden = !meal;
    const preview = document.getElementById('img-preview');
    preview.hidden = true;

    if (meal) {
        // the list has no description, so load the full meal
        const full = await api(`/api/admin/meals/${meal.id}`);
        form.name.value = full.name;
        form.category.value = full.category;
        form.calories.value = full.calories ?? '';
        form.imageUrl.value = full.imageUrl ?? '';
        form.description.value = full.description ?? '';
        form.active.checked = full.active;
        form.querySelectorAll('input[name=allergens]').forEach((c) => { c.checked = full.allergens.includes(c.value); });
        if (full.imageUrl) { preview.src = full.imageUrl; preview.hidden = false; }
    }
    dialog.showModal();
    (meal ? form.name : document.getElementById('catalog-search')).focus();
}
