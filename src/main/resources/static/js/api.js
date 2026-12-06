// MealScore – small wrapper around fetch() for our JSON REST API.

// When the pages are opened from VS Code Live Server (port 5500) the API is on Spring Boot (port 8080).
const API_BASE = location.port === '5500' ? `${location.protocol}//${location.hostname}:8080` : '';

export class ApiError extends Error {
    constructor(status, body) {
        super(body?.message || `Request failed (${status})`);
        this.status = status;
        this.body = body || {};
        this.fieldErrors = this.body.fieldErrors || null;
    }
}

/**
 * Calls the API and returns the parsed JSON (or null for 204).
 * @param {string} path  e.g. "/api/menus/today"
 * @param {{method?: string, body?: any, query?: Record<string, any>}} options
 */
export async function api(path, { method = 'GET', body, query } = {}) {
    let url = API_BASE + path;
    if (query) {
        const params = new URLSearchParams();
        for (const [key, value] of Object.entries(query)) {
            if (value === undefined || value === null || value === '') continue;
            if (Array.isArray(value)) {
                if (value.length) params.append(key, value.join(','));
            } else {
                params.append(key, value);
            }
        }
        const qs = params.toString();
        if (qs) url += '?' + qs;
    }

    const options = { method, credentials: 'include', headers: { Accept: 'application/json' } };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }

    let response;
    try {
        response = await fetch(url, options);
    } catch {
        throw new ApiError(0, { message: 'Cannot reach the server. Please check your connection.' });
    }
    if (response.status === 204) return null;

    const text = await response.text();
    let data = null;
    if (text) {
        try {
            data = JSON.parse(text);
        } catch {
            data = { message: text };
        }
    }
    if (!response.ok) throw new ApiError(response.status, data);
    return data;
}

// ---------- authentication ----------

let currentUserPromise = null;

/** The logged-in user ({id, name, email, role}) or null for guests. Cached per page. */
export function getCurrentUser({ refresh = false } = {}) {
    if (!currentUserPromise || refresh) {
        currentUserPromise = api('/api/auth/me').catch((err) => {
            if (err.status === 401) return null;
            throw err;
        });
    }
    return currentUserPromise;
}

export async function login(email, password) {
    const user = await api('/api/auth/login', { method: 'POST', body: { email, password } });
    currentUserPromise = Promise.resolve(user);
    return user;
}

export async function register(name, email, password) {
    const user = await api('/api/auth/register', { method: 'POST', body: { name, email, password } });
    currentUserPromise = Promise.resolve(user);
    return user;
}

export async function logout() {
    await api('/api/auth/logout', { method: 'POST' });
    currentUserPromise = Promise.resolve(null);
}

/** Only allows redirects to our own pages ("/meal.html?id=3"), never to other sites. */
export function safeRedirect(target, fallback = '/index.html') {
    if (typeof target === 'string' && target.startsWith('/') && !target.startsWith('//') && !target.startsWith('/\\')) {
        return target;
    }
    return fallback;
}

export function loginUrl() {
    return '/login.html?redirect=' + encodeURIComponent(location.pathname + location.search);
}
