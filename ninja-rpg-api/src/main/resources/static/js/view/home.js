import { el, esc, pct, toast } from '../util/format.js';
import { api } from '../service/api.js';
import { state, setCharacters } from '../model/state.js';
import { ELEMENT_COLORS } from '../util/constants.js';
import { mountTeam3D } from './battle3d.js';

function charCard(c, actions = true) {
  const card = el(`<div class="char-card ${c.teamSlot ? 'in-team' : ''}">
    <h3>${esc(c.name)} ${c.main ? '👑' : ''}</h3>
    <div><span class="badge ${c.rarity}">${c.rarity}</span>
    <span class="badge" style="color:${ELEMENT_COLORS[c.element] || '#fff'}">${c.element}</span>
    <span class="badge">${esc(c.village || '')}</span></div>
    <p class="muted">Nv ${c.level} • ⭐ ${c.starRank} • ${c.teamSlot ? 'Time: slot ' + c.teamSlot : 'Fora do time'}</p>
    <div>HP ${c.hp}</div><div class="bar bar-hp"><div style="width:100%"></div></div>
    <div>Chakra ${c.chakra} • ATQ ${c.attack} • DEF ${c.defense} • VEL ${c.speed}</div>
    <div>XP ${c.xp}/${c.xpToNext}</div><div class="bar bar-xp"><div style="width:${pct(c.xp, c.xpToNext)}%"></div></div>
    <div class="jutsus">${c.jutsus.map(j => `<div>• ${esc(j.name)} <span class="muted">(${j.type}, ${j.power} poder, ${j.chakraCost} chakra, CD ${j.cooldown})</span></div>`).join('')}</div>
    ${actions ? `<div style="margin-top:10px;display:flex;gap:6px;flex-wrap:wrap">
      <button class="btn btn-blue btn-team" data-id="${c.playerCharacterId}">${c.teamSlot ? 'Remover do time' : 'Entrar no time'}</button>
      <button class="btn btn-level" data-id="${c.playerCharacterId}">Subir nível (${50 * c.level} ouro)</button>
    </div>` : ''}
  </div>`);
  return card;
}

export async function renderHome(app) {
  app.innerHTML = '<h1>Bem-vindo a Kairen, ' + esc(state.user?.username || '') + '</h1><p class="muted">Seu time tem 4 heróis: 1 principal + 3 secundários. Vença fases da campanha, suba de nível e desafie a arena.</p>';
  const chars = await api.get('/characters');
  setCharacters(chars);
  const grid = el('<div class="grid"></div>');
  const team = chars.filter(c => c.teamSlot);
  team.forEach(c => grid.appendChild(charCard(c, false)));
  app.appendChild(el('<h2>Seu time (4)</h2>'));
  if (localStorage.getItem('ninja.battle3d') !== '0' && team.length) {
    const stage = el('<div class="battle3d-stage team3d-stage"></div>');
    app.appendChild(stage);
    // Sem await: a home não espera o 3D; se falhar, some e fica o 2D.
    mountTeam3D(stage, team).then(ok => { if (!ok) stage.remove(); });
  }
  app.appendChild(grid);
  const events = await api.get('/events/active').catch(() => []);
  if (events.length) {
    const box = el('<div class="card"><h2>Evento ativo</h2></div>');
    events.forEach(e => box.appendChild(el(`<div>🔥 <b>${esc(e.name)}</b> — até ${esc(e.endAt)}</div>`)));
    app.appendChild(box);
  }
}

export async function renderCharacters(app) {
  app.innerHTML = '<h1>Personagens</h1><p class="muted">Clique para montar o time de 4 (1 principal + 3 secundários).</p>';
  const chars = await api.get('/characters');
  setCharacters(chars);
  const grid = el('<div class="grid"></div>');
  chars.forEach(c => grid.appendChild(charCard(c)));
  app.appendChild(grid);
  grid.querySelectorAll('.btn-team').forEach(b => b.onclick = async () => {
    const id = Number(b.dataset.id);
    const inTeam = state.characters.filter(c => c.teamSlot).map(c => c.playerCharacterId);
    const next = inTeam.includes(id) ? inTeam.filter(x => x !== id) : [...inTeam, id];
    if (next.length > 4) { toast('O time tem no máximo 4 personagens'); return; }
    if (next.length === 0) { toast('O time precisa de ao menos 1 personagem'); return; }
    try { setCharacters(await api.put('/team', { playerCharacterIds: next })); toast('Time atualizado'); renderCharacters(app); }
    catch (e) { toast(e.message); }
  });
  grid.querySelectorAll('.btn-level').forEach(b => b.onclick = async () => {
    try {
      const updated = await api.post(`/characters/${b.dataset.id}/level-up`, {}, { idempotent: true });
      state.user.gold -= 50 * (updated.level - 1);
      toast(updated.name + ' subiu para o Nv ' + updated.level + '!');
      renderCharacters(app);
    } catch (e) { toast(e.message); }
  });
}

export async function renderCampaign(app) {
  app.innerHTML = '<h1>Campanha PvE</h1><p class="muted">Capítulo 1: O Despertar de Kairen • Capítulo 2: O Véu Sombrio. Estrelas: 3 se ninguém cair, 2 com metade do HP, 1 se vencer no limite.</p>';
  const stages = await api.get('/campaign/stages');
  const box = el('<div></div>');
  stages.forEach(s => {
    const row = el(`<div class="card list-row"><div><b>Cap. ${s.chapter}.${s.stageOrder} — ${esc(s.name)}</b>
      <div class="muted">Recompensa: ${s.rewardXp} XP • ${s.rewardGold} ouro • ${'⭐'.repeat(s.stars)}${s.stars ? '' : ' (sem estrelas)'}</div></div>
      <button class="btn" ${s.unlocked ? '' : 'disabled'}>${s.unlocked ? 'Lutar' : '🔒 Bloqueada'}</button></div>`);
    row.querySelector('button').onclick = async () => {
      try {
        const battle = await api.post('/battles/pve', { stageId: s.id });
        location.hash = '#battle/' + battle.battleId;
      } catch (e) { toast(e.message); }
    };
    box.appendChild(row);
  });
  app.appendChild(box);
}

export async function renderArena(app) {
  app.innerHTML = '<h1>Arena PvP</h1><p class="muted">Ataques assíncronos: o servidor resolve a batalha contra o time de defesa do oponente. Vitória +25 de rating, derrota −20.</p>';
  const opps = await api.get('/arena/opponents');
  const box = el('<div></div>');
  if (!opps.length) box.appendChild(el('<p class="muted">Sem oponentes ainda — crie outra conta para testar.</p>'));
  opps.forEach(o => {
    const row = el(`<div class="card list-row"><div><b>${esc(o.username)}</b><div class="muted">Rating ${o.rating} • ${o.wins}V / ${o.losses}D</div></div>
      <button class="btn">Atacar</button></div>`);
    row.querySelector('button').onclick = async () => {
      try {
        const battle = await api.post('/arena/attack', { opponentId: o.userId });
        location.hash = '#battle/' + battle.battleId;
      } catch (e) { toast(e.message); }
    };
    box.appendChild(row);
  });
  app.appendChild(box);
}

export async function renderSummon(app) {
  app.innerHTML = '<h1>Invocação</h1><p class="muted">Taxas: Comum 60% • Rara 30% • Épica 9% • Lendária 1%. Garantia: 1 Lendária a cada 80 invocações sem sair. Duplicata vira estrela do personagem.</p>';
  const banners = await api.get('/summon/banners');
  const box = el('<div class="grid"></div>');
  banners.forEach(b => {
    const card = el(`<div class="card"><h3>${esc(b.name)}</h3><p class="muted">${esc(b.type)} • ${b.costAmount} gemas por invocação</p>
      <button class="btn">Invocar 1x</button> <button class="btn btn-blue">Invocar 10x</button><div class="result"></div></div>`);
    const [b1, b10] = card.querySelectorAll('button');
    const doSummon = async (times) => {
      try {
        const res = await api.post(`/summon/${b.id}?times=${times}`, {}, { idempotent: true });
        state.user.freeGems = Math.max(0, state.user.freeGems - b.costAmount * times);
        card.querySelector('.result').innerHTML = res.map(r => `<div>${r.duplicate ? '🔁' : '✨'} <b>${esc(r.name)}</b> — ${r.rarity} ${r.duplicate ? '(duplicata → +1 estrela)' : ''}</div>`).join('');
      } catch (e) { toast(e.message); }
    };
    b1.onclick = () => doSummon(1);
    b10.onclick = () => doSummon(10);
    box.appendChild(card);
  });
  app.appendChild(box);
}

export async function renderShop(app) {
  app.innerHTML = '<h1>Loja</h1>';
  const items = await api.get('/shop');
  const box = el('<div class="grid"></div>');
  items.forEach(it => {
    const card = el(`<div class="card"><h3>${esc(it.item.name)}</h3><p class="muted">${it.item.type} • ${it.item.rarity} • ${it.price} ${it.currency === 'GOLD' ? 'ouro' : 'gemas'} ${it.limitPerPeriod ? `• limite ${it.limitPerPeriod}/${it.period}` : ''}</p>
      <button class="btn">Comprar</button></div>`);
    card.querySelector('button').onclick = async () => {
      try { await api.post(`/shop/${it.id}/buy`, {}, { idempotent: true }); toast('Comprado: ' + it.item.name); }
      catch (e) { toast(e.message); }
    };
    box.appendChild(card);
  });
  app.appendChild(box);
  const inv = await api.get('/inventory').catch(() => []);
  if (inv.length) {
    app.appendChild(el('<h2>Seu inventário</h2>'));
    const list = el('<div></div>');
    inv.forEach(i => list.appendChild(el(`<div class="list-row"><span>${esc(i.item.name)} × ${i.quantity}</span><span class="muted">${i.item.type}</span></div>`)));
    app.appendChild(list);
  }
}

export async function renderMissions(app) {
  app.innerHTML = '<h1>Missões diárias</h1><p class="muted">Renovam à meia-noite de Brasília.</p>';
  const missions = await api.get('/missions');
  const box = el('<div></div>');
  const catalog = { 1: 'Vença 3 batalhas', 2: 'Complete 2 fases', 3: 'Faça 1 invocação' };
  missions.forEach(m => {
    const row = el(`<div class="card list-row"><div><b>${esc(catalog[m.missionId] || 'Missão ' + m.missionId)}</b>
      <div class="muted">Progresso: ${m.progress} • ${m.claimedAt ? '✅ Coletada' : 'Pendente'}</div></div>
      <button class="btn btn-green" ${m.claimedAt ? 'disabled' : ''}>Coletar</button></div>`);
    row.querySelector('button').onclick = async () => {
      try { const r = await api.post(`/missions/${m.missionId}/claim`, {}, { idempotent: true }); toast('Recompensa coletada: ' + r.reward); renderMissions(app); }
      catch (e) { toast(e.message); }
    };
    box.appendChild(row);
  });
  app.appendChild(box);
}

export async function renderSocial(app) {
  app.innerHTML = '<h1>Clã &amp; Amigos</h1>';
  const clans = await api.get('/clans');
  const box = el('<div class="card"><h2>Clãs</h2></div>');
  if (!clans.length) box.appendChild(el('<p class="muted">Nenhum clã ainda.</p>'));
  clans.forEach(c => box.appendChild(el(`<div class="list-row"><span><b>${esc(c.name)}</b> <span class="muted">Nv ${c.level}</span></span><button class="btn" data-id="${c.id}">Entrar</button></div>`)));
  box.querySelectorAll('button[data-id]').forEach(b => b.onclick = async () => {
    try { await api.post(`/clans/${b.dataset.id}/join`, {}); toast('Você entrou no clã!'); } catch (e) { toast(e.message); }
  });
  const create = el(`<div style="margin-top:10px"><input id="clanName" placeholder="Nome do novo clã"><button class="btn" id="btnClan">Criar clã</button></div>`);
  create.querySelector('#btnClan').onclick = async () => {
    try { await api.post('/clans', { name: create.querySelector('#clanName').value, description: '' }); toast('Clã criado!'); renderSocial(app); }
    catch (e) { toast(e.message); }
  };
  box.appendChild(create);
  app.appendChild(box);
  const friends = await api.get('/friends');
  const fbox = el('<div class="card"><h2>Amigos</h2></div>');
  fbox.appendChild(el(`<p class="muted">${friends.length} amizade(s)/pedido(s).</p>`));
  const add = el(`<div><input id="friendId" type="number" placeholder="ID do usuário"><button class="btn" id="btnFriend">Adicionar amigo</button></div>`);
  add.querySelector('#btnFriend').onclick = async () => {
    try { await api.post('/friends/requests', { userId: Number(add.querySelector('#friendId').value) }); toast('Pedido enviado'); }
    catch (e) { toast(e.message); }
  };
  fbox.appendChild(add);
  app.appendChild(fbox);
}
