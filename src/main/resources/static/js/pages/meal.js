// Meal Detail – info, average score, rating distribution, rate & comment form, comments.
import { api, loginUrl } from '../api.js';
import { initPage } from '../layout.js';
import {
    StarInput, allergenChips, categoryLabel, distributionBars, emptyState, errorHtml, escapeHtml, fmtDate,
    fmtLongDate, fmtScore, mealImage, stars, toast, todayIso, withBusy,
} from '../ui.js';

const content = document.getElementById('content');
const user = await initPage('');
const params = new URLSearchParams(location.search);
const mealId = Number(params.get('id'));
let selectedMenuId = Number(params.get('menuId')) || null;

let meal = null;
let ratings = [];
let lastResult = null;   // scores returned by the last rating action

if (!mealId) {
    content.innerHTML = emptyState('🤔', 'Meal not found', 'No meal was selected.', '<a class="btn btn-primary" href="/index.html">Back to today\'s menu</a>');
} else {
    load();
}

async function load() {
    try {
        [meal, ratings] = await Promise.all([api(`/api/meals/${mealId}`), api(`/api/meals/${mealId}/ratings`)]);
        render();
    } catch (err) {
        content.innerHTML = err.status === 404
            ? emptyState('🤔', 'Meal not found', 'This meal does not exist.', '<a class="btn btn-primary" href="/index.html">Back to today\'s menu</a>')
            : errorHtml(err);
    }
}

/** Reloads the data after a rating change and updates the page without a full reload. */
async function refresh() {
    [meal, ratings] = await Promise.all([api(`/api/meals/${mealId}`), api(`/api/meals/${mealId}/ratings`)]);
    document.getElementById('overall-score').innerHTML = overallScore();
    document.getElementById('dist').innerHTML = distributionBars(meal.distribution);
    renderRatePanel();
    renderComments();
}

function overallScore() {
    const s = meal.score;
    if (s.average == null) return `${stars(null, 'lg')}<span class="muted">No ratings yet</span>`;
    return `${stars(s.average, 'lg')}<span class="avg">${fmtScore(s.average)}</span><span class="muted">/ ${s.count} rating${s.count === 1 ? '' : 's'}</span>`;
}

function render() {
    document.title = `${meal.name} – MealScore`;
    const kcal = meal.calories != null ? ` · ${meal.calories} kcal` : '';
    content.innerHTML = `
    <nav class="small" style="margin-bottom:12px"><a href="javascript:history.back()">← Back</a></nav>
    <article>
        <div class="meal-hero">
            ${mealImage(meal)}
            <div class="meal-info">
                <span class="chip">${escapeHtml(categoryLabel(meal.category))}</span>
                <h1>${escapeHtml(meal.name)}</h1>
                <p class="muted">${escapeHtml(categoryLabel(meal.category))}${kcal}</p>
                <div class="big-score" id="overall-score">${overallScore()}</div>
                ${meal.allergens.length ? `<p>${allergenChips(meal.allergens)}</p>` : '<p><span class="chip success">No listed allergens</span></p>'}
                ${!meal.active ? '<p class="notice">This meal is no longer served by the cafeteria.</p>' : ''}
                ${meal.description ? `<p>${escapeHtml(meal.description)}</p>` : ''}
            </div>
        </div>
        <div class="detail-grid">
            <section class="panel" aria-labelledby="dist-title">
                <h2 id="dist-title">Rating distribution</h2>
                <div id="dist">${distributionBars(meal.distribution)}</div>
            </section>
            <section class="panel rate-panel" id="rate-panel" aria-labelledby="rate-title"></section>
        </div>
        <section class="panel" aria-labelledby="comments-title">
            <h2 id="comments-title">Comments <span class="muted" id="comment-count"></span></h2>
            <div id="comments"></div>
        </section>
    </article>`;
    renderRatePanel();
    renderComments();
}

function servingLabel(s) {
    return s.date === todayIso() ? `Today (${fmtLongDate(s.date)})` : fmtLongDate(s.date);
}

function renderRatePanel() {
    const panel = document.getElementById('rate-panel');
    const title = '<h2 id="rate-title">Rate this meal</h2>';

    if (!user) {
        panel.innerHTML = `${title}<p class="muted">Log in to rate this meal and leave a comment.</p>
            <a class="btn btn-primary" href="${loginUrl()}">Log in to rate</a>`;
        return;
    }

    if (user.role === 'ADMIN') {
        panel.innerHTML = `<h2 id="rate-title">Moderation</h2>
            <p class="muted">Admins cannot rate meals or write comments. You can delete inappropriate comments
            below, or see every student's ratings on the All Ratings page.</p>
            <a class="btn btn-primary" href="/admin/ratings.html">All Ratings</a>`;
        return;
    }

    const ratable = meal.servings.filter((s) => s.ratable);
    if (!ratable.length) {
        const next = meal.servings.filter((s) => !s.ratable).at(-1);
        panel.innerHTML = `${title}<p class="muted">You can rate a meal once it has been served (today or earlier).</p>
            ${next ? `<p>📅 Next time on the menu: <strong>${fmtLongDate(next.date)}</strong></p>` : ''}`;
        return;
    }

    let serving = ratable.find((s) => s.menuId === selectedMenuId) || ratable[0];
    selectedMenuId = serving.menuId;

    panel.innerHTML = `${title}
        ${ratable.length > 1
            ? `<div class="field"><label for="serving">Day you ate it</label>
                <select class="input" id="serving">${ratable.map((s) =>
                    `<option value="${s.menuId}" ${s.menuId === serving.menuId ? 'selected' : ''}>${servingLabel(s)}${s.myRating ? ' – rated ✓' : ''}</option>`).join('')}
                </select></div>`
            : `<p class="muted">Served on <strong>${servingLabel(serving)}</strong></p>`}
        <div class="serving-scores" id="serving-scores" aria-live="polite"></div>
        <form id="rate-form" class="form-grid" novalidate>
            <div id="star-slot"></div>
            <div class="field">
                <label for="comment">Comment <span class="muted small">(optional)</span></label>
                <textarea class="input" id="comment" name="comment" maxlength="300" placeholder="Write a comment (optional)…"></textarea>
            </div>
            <div class="form-row">
                <span class="char-count" id="char-count">0 / 300</span>
                <div class="actions">
                    <button type="button" class="btn btn-danger-outline" id="delete-rating" hidden>Delete</button>
                    <button type="submit" class="btn btn-success" id="submit-rating">Submit</button>
                </div>
            </div>
        </form>`;

    const form = document.getElementById('rate-form');
    const comment = document.getElementById('comment');
    const charCount = document.getElementById('char-count');
    const submitBtn = document.getElementById('submit-rating');
    const deleteBtn = document.getElementById('delete-rating');
    const starInput = new StarInput(document.getElementById('star-slot'));

    const updateCount = () => { charCount.textContent = `${comment.value.length} / 300`; };
    comment.addEventListener('input', updateCount);

    const fill = () => {
        const mine = serving.myRating;
        starInput.set(mine?.score ?? 0);
        comment.value = mine?.comment ?? '';
        updateCount();
        submitBtn.textContent = mine ? 'Update rating' : 'Submit';
        deleteBtn.hidden = !mine;
        const day = lastResult && lastResult.menuId === serving.menuId
            ? `<span class="chip warn">Day score: ★ ${fmtScore(lastResult.dayScore.average)} (${lastResult.dayScore.count})</span>` : '';
        document.getElementById('serving-scores').innerHTML =
            `<span class="chip">Score this day: ${serving.score.average != null ? `★ ${fmtScore(serving.score.average)} (${serving.score.count})` : 'no ratings yet'}</span>${day}`;
    };
    fill();

    document.getElementById('serving')?.addEventListener('change', (e) => {
        selectedMenuId = Number(e.target.value);
        serving = ratable.find((s) => s.menuId === selectedMenuId);
        fill();
    });

    form.addEventListener('submit', async (e) => {
        e.preventDefault();
        if (!starInput.value) {
            toast('Please choose 1 to 5 stars first', 'error');
            starInput.buttons[0].focus();
            return;
        }
        const body = { score: starInput.value, comment: comment.value.trim() };
        await withBusy(submitBtn, async () => {
            try {
                const mine = serving.myRating;
                lastResult = mine
                    ? await api(`/api/ratings/${mine.id}`, { method: 'PUT', body })
                    : await api(`/api/meals/${mealId}/ratings`, { method: 'POST', body: { ...body, menuId: serving.menuId } });
                toast(mine ? 'Your rating was updated' : 'Thanks! Your rating was saved');
                await refresh();
            } catch (err) {
                toast(err.message, 'error');
            }
        }, 'Saving…');
    });

    deleteBtn.addEventListener('click', async () => {
        if (!serving.myRating || !confirm('Delete your rating for this day?')) return;
        await withBusy(deleteBtn, async () => {
            try {
                lastResult = await api(`/api/ratings/${serving.myRating.id}`, { method: 'DELETE' });
                toast('Your rating was deleted', 'info');
                await refresh();
            } catch (err) {
                toast(err.message, 'error');
            }
        });
    });
}

function renderComments() {
    const withComment = ratings.filter((r) => r.comment);
    document.getElementById('comment-count').textContent = `(${withComment.length})`;
    const box = document.getElementById('comments');
    if (!withComment.length) {
        box.innerHTML = '<p class="muted">No comments yet. Be the first to share your opinion!</p>';
        return;
    }
    const isAdmin = user?.role === 'ADMIN';
    box.innerHTML = `<ul class="comment-list">${withComment.map((r) => `
        <li class="comment">
            <div class="comment-head">
                <strong>${escapeHtml(r.authorName)}</strong>
                ${r.mine ? '<span class="chip">You</span>' : ''}
                ${stars(r.score, 'sm')}
                <span class="muted small date" title="Served on ${fmtDate(r.menuDate)}">${fmtDate(r.createdAt)}</span>
                ${isAdmin ? `<button class="btn-link danger small" data-delete-comment="${r.id}" type="button">Delete</button>` : ''}
            </div>
            <p>${escapeHtml(r.comment)}</p>
        </li>`).join('')}</ul>`;

    box.querySelectorAll('[data-delete-comment]').forEach((btn) => btn.addEventListener('click', async () => {
        if (!confirm('Delete this comment? The star score stays.')) return;
        try {
            await api(`/api/admin/comments/${btn.dataset.deleteComment}`, { method: 'DELETE' });
            toast('Comment deleted', 'info');
            await refresh();
        } catch (err) {
            toast(err.message, 'error');
        }
    }));
}
