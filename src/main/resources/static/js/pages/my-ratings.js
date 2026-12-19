// My Ratings – all ratings of the logged-in user with inline edit / delete.
import { api, loginUrl } from '../api.js';
import { initPage } from '../layout.js';
import { StarInput, categoryLabel, emptyState, errorHtml, escapeHtml, fmtLongDate, stars, toast } from '../ui.js';

const content = document.getElementById('content');
const user = await initPage('my-ratings');
if (!user) location.replace(loginUrl());
// admins do not rate; their page is "All Ratings"
if (user?.role === 'ADMIN') location.replace('/admin/ratings.html');

let ratings = [];
let editingId = null;

try {
    ratings = await api('/api/users/me/ratings');
    render();
} catch (err) {
    content.innerHTML = errorHtml(err);
}

function render() {
    const head = `<div class="page-head"><h1>My Ratings</h1><span class="muted">${ratings.length} rating${ratings.length === 1 ? '' : 's'}</span></div>`;
    if (!ratings.length) {
        content.innerHTML = head + emptyState('⭐', 'You have not rated any meals yet',
            'Rate the dishes you ate today to help other students.', '<a class="btn btn-primary" href="/index.html">Rate today\'s menu</a>');
        return;
    }
    content.innerHTML = `${head}
    <div class="table-wrap"><table class="table">
        <thead><tr><th scope="col">Day</th><th scope="col">Meal</th><th scope="col">Rating</th><th scope="col">Comment</th><th scope="col" class="num">Actions</th></tr></thead>
        <tbody>${ratings.map(row).join('')}</tbody>
    </table></div>`;

    content.querySelectorAll('[data-edit]').forEach((b) => b.addEventListener('click', () => { editingId = Number(b.dataset.edit); render(); }));
    content.querySelectorAll('[data-delete]').forEach((b) => b.addEventListener('click', () => remove(Number(b.dataset.delete))));

    if (editingId) setupEditor();
}

function row(r) {
    const meal = `<a href="/meal.html?id=${r.mealId}&menuId=${r.menuId}"><strong>${escapeHtml(r.mealName)}</strong></a>
        <div class="muted small">${escapeHtml(categoryLabel(r.mealCategory))}</div>`;
    if (r.id === editingId) {
        return `<tr><td>${fmtLongDate(r.menuDate)}</td><td>${meal}</td>
            <td colspan="3"><form id="edit-form" class="form-grid">
                <div id="edit-stars"></div>
                <textarea class="input" id="edit-comment" maxlength="300" aria-label="Comment">${escapeHtml(r.comment ?? '')}</textarea>
                <div class="actions"><button class="btn btn-success btn-sm" type="submit">Save</button>
                <button class="btn btn-outline btn-sm" type="button" id="edit-cancel">Cancel</button></div>
            </form></td></tr>`;
    }
    return `<tr>
        <td style="white-space:nowrap">${fmtLongDate(r.menuDate)}</td>
        <td>${meal}</td>
        <td style="white-space:nowrap">${stars(r.score, 'sm')} ${r.score}</td>
        <td class="comment-cell">${r.comment ? escapeHtml(r.comment) : '<span class="muted">—</span>'}</td>
        <td><div class="row-actions">
            <button class="btn-link" type="button" data-edit="${r.id}">Edit</button>
            <button class="btn-link danger" type="button" data-delete="${r.id}">Delete</button>
        </div></td></tr>`;
}

function setupEditor() {
    const r = ratings.find((x) => x.id === editingId);
    const starInput = new StarInput(document.getElementById('edit-stars'), { value: r.score });
    document.getElementById('edit-cancel').onclick = () => { editingId = null; render(); };
    document.getElementById('edit-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const result = await api(`/api/ratings/${r.id}`, {
                method: 'PUT',
                body: { score: starInput.value, comment: document.getElementById('edit-comment').value.trim() },
            });
            Object.assign(r, result.rating);
            editingId = null;
            toast('Rating updated');
            render();
        } catch (err) {
            toast(err.message, 'error');
        }
    });
}

async function remove(id) {
    if (!confirm('Delete this rating?')) return;
    try {
        await api(`/api/ratings/${id}`, { method: 'DELETE' });
        ratings = ratings.filter((r) => r.id !== id);
        toast('Rating deleted', 'info');
        render();
    } catch (err) {
        toast(err.message, 'error');
    }
}
