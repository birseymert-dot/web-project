// Home – Today's Menu: one card per dish with today's score, plus the overall day score.
import { api } from '../api.js';
import { initPage } from '../layout.js';
import { dayScoreBadge, emptyState, errorHtml, fmtLongDate, mealCard, stars, todayIso } from '../ui.js';

const content = document.getElementById('content');
const user = await initPage('today');

try {
    const day = await api('/api/menus/today');
    render(day);
} catch (err) {
    content.innerHTML = errorHtml(err);
}

function render(day) {
    const title = `<div class="page-head"><h1>Today's Menu – ${fmtLongDate(day.date || todayIso())}</h1>
        <a class="btn btn-outline btn-sm" href="/weekly.html">Weekly menu →</a></div>`;

    if (!day.menuId || !day.dishes.length) {
        const weekend = day.dayOfWeek === 'SATURDAY' || day.dayOfWeek === 'SUNDAY';
        content.innerHTML = title + (weekend
            ? emptyState('😴', 'The cafeteria is closed today',
                'Meals are served Monday to Friday. Check this week\'s menu and scores.',
                '<a class="btn btn-primary" href="/weekly.html">See weekly menu</a>')
            : emptyState('🍽️', 'No menu for today',
                'The cafeteria has not published a menu for today. Have a look at the weekly menu.',
                '<a class="btn btn-primary" href="/weekly.html">See weekly menu</a>'));
        return;
    }

    const cards = day.dishes.map((dish) => {
        let footer = '';
        if (dish.myRating) {
            footer = `Your rating: ${stars(dish.myRating.score, 'sm')}`;
        } else if (user) {
            footer = '<span style="color:var(--primary);font-weight:600">Rate this dish →</span>';
        }
        return mealCard(dish, {
            href: `/meal.html?id=${dish.mealId}&menuId=${day.menuId}`,
            score: dish.score,
            footer,
        });
    }).join('');

    const hint = user ? '' : `<p class="notice">👋 <a href="/login.html?redirect=%2Findex.html">Log in</a> to rate today's dishes.</p>`;

    content.innerHTML = `${title}
        ${dayScoreBadge(day.dayScore, { suffix: 'ratings today' })}
        ${hint}
        <div class="meal-grid">${cards}</div>`;
}
