// Admin – Comment moderation: latest comments, delete inappropriate ones (the star score stays).
import { api } from '../api.js';
import { initAdminPage } from '../layout.js';
import { emptyState, errorHtml, escapeHtml, fmtDate, fmtLongDate, stars, toast } from '../ui.js';

const content = document.getElementById('content');
if (!(await initAdminPage('comments'))) throw new Error('not admin');

let limit = 50;
content.innerHTML = `
    <div class="page-head"><h1>Comments</h1>
        <label class="small">Show
            <select class="input" id="limit" style="width:auto;display:inline-block;min-height:34px;padding:4px 8px">
                <option>20</option><option selected>50</option><option>100</option><option>200</option>
            </select> latest</label></div>
    <p class="muted">Deleting a comment removes only its text; the star rating stays in the scores.</p>
    <div id="list"></div>`;

document.getElementById('limit').addEventListener('change', (e) => { limit = Number(e.target.value); load(); });
load();

async function load() {
    const box = document.getElementById('list');
    try {
        const comments = await api('/api/admin/comments', { query: { limit } });
        if (!comments.length) {
            box.innerHTML = emptyState('💬', 'No comments yet');
            return;
        }
        box.innerHTML = `<div class="table-wrap"><table class="table">
            <thead><tr><th scope="col">Written</th><th scope="col">Meal / day</th><th scope="col">Author</th>
                <th scope="col">Rating</th><th scope="col">Comment</th><th scope="col" class="num">Action</th></tr></thead>
            <tbody>${comments.map((c) => `<tr>
                <td style="white-space:nowrap">${fmtDate(c.createdAt)}</td>
                <td><a href="/meal.html?id=${c.mealId}">${escapeHtml(c.mealName)}</a><div class="muted small">${fmtLongDate(c.menuDate)}</div></td>
                <td>${escapeHtml(c.authorName)}<div class="muted small">${escapeHtml(c.authorEmail)}</div></td>
                <td style="white-space:nowrap">${stars(c.score, 'sm')}</td>
                <td class="comment-cell">${escapeHtml(c.comment)}</td>
                <td><div class="row-actions"><button class="btn btn-danger-outline btn-sm" type="button" data-id="${c.id}">Delete</button></div></td>
            </tr>`).join('')}</tbody></table></div>`;
        box.querySelectorAll('[data-id]').forEach((b) => b.addEventListener('click', async () => {
            if (!confirm('Delete this comment?')) return;
            try {
                await api(`/api/admin/comments/${b.dataset.id}`, { method: 'DELETE' });
                toast('Comment deleted', 'info');
                b.closest('tr').remove();
            } catch (err) {
                toast(err.message, 'error');
            }
        }));
    } catch (err) {
        box.innerHTML = errorHtml(err);
    }
}
