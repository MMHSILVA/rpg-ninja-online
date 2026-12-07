import { el, esc, toast } from '../util/format.js';
import { api } from '../service/api.js';
import { state, setUser } from '../model/state.js';
import { connectWs } from '../service/ws.js';

export function renderAuth(app) {
  app.innerHTML = '';
  const wrap = el(`<div class="form card">
    <h1>RPG Ninja Online</h1>
    <p class="muted">Continente de Kairen — 6 vilas, 12 heróis originais, batalhas por turnos com combos.</p>
    <div style="height:14px"></div>
    <label>Nome de usuário</label><input id="username" placeholder="Ex.: RenKagura">
    <label>E-mail</label><input id="email" type="email" placeholder="voce@email.com">
    <label>Senha</label><input id="password" type="password" placeholder="mín. 6 caracteres">
    <button id="btnLogin" class="btn" style="width:100%">Entrar</button>
    <div style="height:8px"></div>
    <button id="btnRegister" class="btn btn-blue" style="width:100%">Criar conta (ganha 4 heróis iniciais)</button>
    <p class="muted" style="margin-top:10px">Ao criar a conta você recebe Ren Kagura (principal), Mira Sazanami, Sora Inazuma e Dain Kurogane, 500 de ouro e 50 gemas.</p>
  </div>`);
  app.appendChild(wrap);
  const read = () => ({
    username: wrap.querySelector('#username').value.trim(),
    email: wrap.querySelector('#email').value.trim(),
    password: wrap.querySelector('#password').value,
  });
  async function done(res) {
    api.setAuth(res.token, res.refreshToken);
    setUser(res);
    connectWs(() => refreshWallet());
    toast('Bem-vindo(a), ' + res.username + '!');
    location.hash = '#home';
    window.dispatchEvent(new HashChangeEvent('hashchange'));
  }
  wrap.querySelector('#btnLogin').onclick = async () => {
    try { const { email, password } = read(); done(await api.post('/auth/login', { email, password })); }
    catch (e) { toast(e.message); }
  };
  wrap.querySelector('#btnRegister').onclick = async () => {
    try { done(await api.post('/auth/register', read())); }
    catch (e) { toast(e.message); }
  };
}

export async function refreshWallet() {
  const w = document.getElementById('wallet');
  if (!state.user || !w) return;
  try {
    const chars = await api.get('/characters');
    w.innerHTML = `🪙 ${state.user.gold} ouro &nbsp; 💎 ${state.user.freeGems + state.user.premiumGems} gemas`;
    void chars;
  } catch { /* mantém valores da sessão */ }
  if (state.user) w.innerHTML = `🪙 ${state.user.gold} ouro &nbsp; 💎 ${state.user.freeGems + state.user.premiumGems} gemas`;
}
