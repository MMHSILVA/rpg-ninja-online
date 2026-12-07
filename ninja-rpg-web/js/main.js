import { api } from './service/api.js';
import { state } from './model/state.js';
import { refreshWallet } from './view/auth.js';
import { showAuth } from './controller/auth.js';
import { showRoute } from './controller/game.js';
import { showBattle } from './controller/battle.js';
import { connectWs, disconnectWs } from './service/ws.js';

const app = document.getElementById('app');
const nav = document.getElementById('nav');
const wallet = document.getElementById('wallet');
const logoutBtn = document.getElementById('logoutBtn');

function updateChrome() {
  const logged = api.loggedIn;
  nav.classList.toggle('hidden', !logged);
  wallet.classList.toggle('hidden', !logged);
  logoutBtn.classList.toggle('hidden', !logged);
  if (logged && state.user) {
    wallet.innerHTML = `🪙 ${state.user.gold} ouro &nbsp; 💎 ${state.user.freeGems + state.user.premiumGems} gemas`;
  }
}

async function router() {
  updateChrome();
  const hash = location.hash.replace(/^#/, '') || 'home';
  if (!api.loggedIn) { showAuth(app); return; }
  if (!state.user) {
    try { const me = await api.get('/auth/me'); state.user = me; updateChrome(); }
    catch { api.clearAuth(); showAuth(app); return; }
  }
  const [route, param] = hash.split('/');
  if (route === 'battle' && param) { await showBattle(app, param); return; }
  await showRoute(app, route);
}

document.querySelectorAll('#nav button').forEach(b => {
  b.onclick = () => { location.hash = '#' + b.dataset.route; };
});
logoutBtn.onclick = () => {
  api.clearAuth();
  disconnectWs();
  state.user = null;
  location.hash = '#home';
  router();
};

window.addEventListener('hashchange', router);
if (api.loggedIn) connectWs(() => updateChrome());
router();
