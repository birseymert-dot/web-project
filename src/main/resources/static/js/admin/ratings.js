// Admin – All Ratings: every rating of every student in one table.
// The admin can remove only the comment text (score stays) or the whole rating.
import { api } from '../api.js';
import { initAdminPage } from '../layout.js';
import { emptyState, errorHtml, escapeHtml, fmtDate, fmtLongDate, stars, toast } from '../ui.js';

/** Case- and Turkish-character-insensitive text for searching ("Çorba" matches "corba"). */
const fold = (s) => s.toLocaleLowerCase('tr').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/ı/g, 'i');

const content = document.getElementById('content');
if (!(await initAdminPage('ratings'))) throw new Error('not admin');

let ratings = [];
const filter = { text: '', score: '', commentsOnly: false };

content.innerHTML = `
    <div class="page-head"><h1>All Ratings</h1><span class="muted" id="count"></span></div>
    <p class="muted">Every student's ratings and comments. <strong>Delete comment</strong> removes only the text (the stars
        stay in the scores); <strong>Delete rating</strong> removes the whole rating and updates the averages.</p>
    <div class="toolbar">
        <input class="input" id="f-text" type="search" placeholder="Search meal, student or comment…" aria-label="Search">
        <select class="input" id="f-score" aria-label="Stars">
            <option value="">All stars</option>
            <option value="5">★★★★★ 5</option><option value="4">★★★★ 4</option><option value="3">★★★ 3</option>
            <option value="2">★★ 2</option><option value="1">★ 1</option>
        </select>
        <label class="checkbox"><input type="checkbox" id="f-comments"> Only with a comment</label>
    </div>
    <div id="list"><div class="loading"><div class="spinner"></div></div></div>`;

document.getElementById('f-text').addEventListener('input', (e) => { filter.text = fold(e.target.value.trim()); render(); });
document.getElementById('f-score').addEventListener('change', (e) => { filter.score = e.target.value; render(); });
document.getElementById('f-comments').addEventListener('change', (e) => { filter.commentsOnly = e.target.checked; render(); });

try {
    ratings = await api('/api/admin/ratings', { query: { limit: 1000 } });
    render();
} catch (err) {
    document.getElementById('list').innerHTML = errorHtml(err);
}

function visible() {
    return ratings.filter((r) =>
        (!filter.score || r.score === Number(filter.score))
        && (!filter.commentsOnly || r.comment)
        && (!filter.text || fold(`${r.mealName} ${r.authorName} ${r.authorEmail} ${r.comment ?? ''}`).includes(filter.text)));
}

function render() {
    const box = document.getElementById('list');
    const rows = visible();
    document.getElementById('count').textContent =
        rows.length === ratings.length ? `${ratings.length} ratings` : `${rows.length} of ${ratings.length} ratings`;
    if (!ratings.length) {
        box.innerHTML = emptyState('⭐', 'No ratings yet');
        return;
    }
    if (!rows.length) {
        box.innerHTML = emptyState('🔍', 'No ratings match the filters');
        return;
    }
    box.innerHTML = `<div class="table-wrap"><table class="table">
        <thead><tr><th scope="col">Written</th><th scope="col">Meal / day</th><th scope="col">Student</th>
            <th scope="col">Rating</th><th scope="col">Comment</th><th scope="col" class="num">Actions</th></tr></thead>
        <tbody>${rows.map((r) => `<tr>
            <td style="white-space:nowrap">${fmtDate(r.createdAt)}</td>
            <td><a href="/meal.html?id=${r.mealId}">${escapeHtml(r.mealName)}</a><div class="muted small">${fmtLongDate(r.menuDate)}</div></td>
            <td>${escapeHtml(r.authorName)}<div class="muted small">${escapeHtml(r.authorEmail)}</div></td>
            <td style="white-space:nowrap">${stars(r.score, 'sm')} ${r.score}</td>
            <td class="comment-cell">${r.comment ? escapeHtml(r.comment) : '<span class="muted">—</span>'}</td>
            <td><div class="row-actions">
                ${r.comment ? `<button class="btn-link danger" type="button" data-comment="${r.id}">Delete comment</button>` : ''}
                <button class="btn btn-danger-outline btn-sm" type="button" data-rating="${r.id}">Delete rating</button>
            </div></td>
        </tr>`).join('')}</tbody></table></div>`;

    box.querySelectorAll('[data-comment]').forEach((b) => b.addEventListener('click', () => deleteComment(Number(b.dataset.comment))));
    box.querySelectorAll('[data-rating]').forEach((b) => b.addEventListener('click', () => deleteRating(Number(b.dataset.rating))));
}

async function deleteComment(id) {
    if (!confirm('Delete this comment? The star rating stays.')) return;
    try {
        await api(`/api/admin/comments/${id}`, { method: 'DELETE' });
        ratings.find((r) => r.id === id).comment = null;
        toast('Comment deleted', 'info');
        render();
    } catch (err) {
        toast(err.message, 'error');
    }
}

async function deleteRating(id) {
    if (!confirm('Delete this whole rating (stars and comment)? The averages will be recalculated.')) return;
    try {
        await api(`/api/ratings/${id}`, { method: 'DELETE' });
        ratings = ratings.filter((r) => r.id !== id);
        toast('Rating deleted', 'info');
        render();
    } catch (err) {
        toast(err.message, 'error');
    }
}
