import { API_BASE, uuid } from '../util/constants.js';

/** Fetch wrapper: JWT no header, Idempotency-Key nos POSTs que gastam/concedem, erro {code,message}. */
const TOKEN_KEY = 'ninja_token';
const REFRESH_KEY = 'ninja_refresh';

export const api = {
  get token() { return localStorage.getItem(TOKEN_KEY); },
  setAuth(token, refresh) {
    localStorage.setItem(TOKEN_KEY, token);
    if (refresh) localStorage.setItem(REFRESH_KEY, refresh);
  },
  clearAuth() { localStorage.removeItem(TOKEN_KEY); localStorage.removeItem(REFRESH_KEY); },
  get loggedIn() { return !!this.token; },

  async request(path, { method = 'GET', body = null, idempotent = false } = {}) {
    const headers = { 'Content-Type': 'application/json' };
    if (this.token) headers.Authorization = 'Bearer ' + this.token;
    if (idempotent && method !== 'GET') headers['Idempotency-Key'] = uuid();
    const res = await fetch(API_BASE + path, { method, headers, body: body ? JSON.stringify(body) : null });
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }
    if (!res.ok) {
      const msg = data && data.message ? data.message : 'Erro ' + res.status;
      const err = new Error(msg);
      err.code = data && data.code ? data.code : 'ERRO';
      err.status = res.status;
      throw err;
    }
    return data;
  },
  get(path) { return this.request(path); },
  post(path, body, opts) { return this.request(path, { method: 'POST', body, ...opts }); },
  put(path, body) { return this.request(path, { method: 'PUT', body }); },
  del(path) { return this.request(path, { method: 'DELETE' }); },
};
