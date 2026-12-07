import { el, esc, pct, toast } from '../util/format.js';
import { api } from '../service/api.js';
import { state, setBattle } from '../model/state.js';

function fighterHtml(f, currentId) {
  return `<div class="fighter ${f.id === currentId ? 'active' : ''} ${f.alive ? '' : 'fainted'}">
    <b>${esc(f.name)}</b> <span class="muted">${f.element} • ${f.team === 'A' ? 'Seu time' : 'Inimigo'}</span>
    <div>HP ${f.hp}/${f.maxHp}</div><div class="bar bar-hp"><div style="width:${pct(f.hp, f.maxHp)}%"></div></div>
    <div>Chakra ${f.chakra}/${f.maxChakra}</div><div class="bar bar-chakra"><div style="width:${pct(f.chakra, f.maxChakra)}%"></div></div>
    <div class="muted">ATQ ${f.attack} • DEF ${f.defense} • VEL ${f.speed}${f.shield ? ' • 🛡️ ' + f.shield : ''}${f.statuses.length ? ' • ' + f.statuses.join(', ') : ''}</div>
  </div>`;
}

export async function renderBattle(app, battleId) {
  app.innerHTML = '<h1>Batalha</h1><p class="muted">Carregando...</p>';
  let battle;
  try { battle = await api.get(`/battles/${battleId}`); }
  catch (e) { app.innerHTML = '<p>' + esc(e.message) + '</p>'; return; }
  setBattle(battle);
  draw(app, battle, battleId);
}

function draw(app, battle, battleId) {
  const teamA = battle.fighters.filter(f => f.team === 'A');
  const teamB = battle.fighters.filter(f => f.team === 'B');
  const current = battle.fighters.find(f => f.id === battle.currentActorId);
  const myTurn = current && current.team === 'A' && !battle.finished;
  app.innerHTML = '';
  const head = el(`<div class="card"><h1>Rodada ${battle.round} ${battle.comboCount > 1 ? `<span class="combo">🔥 Combo x${battle.comboCount} (+${Math.min(50, (battle.comboCount - 1) * 10)}% dano)</span>` : ''}</h1>
    <p>${battle.finished ? (battle.winnerTeam === 'A' ? '🏆 Vitória!' : battle.winnerTeam === 'DRAW' ? '🤝 Empate' : '💀 Derrota') : (myTurn ? 'Sua vez: <b>' + esc(current.name) + '</b> — escolha um jutsu' : 'Vez do inimigo: ' + esc(current ? current.name : ''))}</p></div>`);
  app.appendChild(head);
  const arena = el(`<div class="battle-arena">
    <div><h2>Seu time</h2>${teamA.map(f => fighterHtml(f, battle.currentActorId)).join('')}</div>
    <div><h2>Inimigos</h2>${teamB.map(f => fighterHtml(f, battle.currentActorId)).join('')}</div>
  </div>`);
  app.appendChild(arena);

  if (!battle.finished && myTurn) {
    const pc = state.characters.find(c => 'P:' + c.playerCharacterId === current.id);
    const actions = el('<div class="card"><h2>Jutsus de ' + esc(current.name) + '</h2></div>');
    const jutsus = pc ? pc.jutsus : [];
    if (!jutsus.length) actions.appendChild(el('<p class="muted">Jutsus não carregados — volte e entre na batalha pela Campanha.</p>'));
    jutsus.forEach(j => {
      const cd = (current.cooldowns && current.cooldowns[j.id]) || 0;
      const btn = el(`<button class="jutsu-btn" ${j.chakraCost > current.chakra || cd > 0 ? 'disabled' : ''}>
        <b>${esc(j.name)}</b> — ${j.type} • ${j.element} • ${j.power} poder • ${j.chakraCost} chakra
        ${cd > 0 ? ` • em cooldown (${cd})` : ''} • alvo: ${j.targetType}</button>`);
      btn.onclick = async () => {
        // Alvo: inimigo vivo com menos HP (ataque) ou aliado com menos HP (cura)
        let targetId = null;
        if (j.targetType === 'SELF') targetId = current.id;
        else if (j.type === 'HEAL' || j.type === 'BUFF') {
          targetId = teamA.filter(f => f.alive).sort((a, b) => a.hp / a.maxHp - b.hp / b.maxHp)[0]?.id;
        } else if (j.targetType === 'ALL_ENEMIES') targetId = teamB.find(f => f.alive)?.id;
        else targetId = teamB.filter(f => f.alive).sort((a, b) => a.hp - b.hp)[0]?.id;
        try {
          const next = await api.post(`/battles/${battleId}/actions`, {
            actorId: current.id, jutsuId: j.id, targetId, actionSeq: battle.expectedSeq,
          });
          setBattle(next);
          draw(app, next, battleId);
        } catch (e) { toast(e.message); }
      };
      actions.appendChild(btn);
    });
    app.appendChild(actions);
  }
  if (battle.finished) {
    const back = el(`<div class="card"><button class="btn" id="btnBack">Voltar para a Campanha</button>
      <button class="btn btn-ghost" id="btnReplay">Ver replay (log)</button></div>`);
    back.querySelector('#btnBack').onclick = () => { location.hash = '#campaign'; };
    back.querySelector('#btnReplay').onclick = async () => {
      const log = await api.get(`/battles/${battleId}/replay`);
      toast('Replay: ' + log.length + ' eventos registrados');
    };
    app.appendChild(back);
  }
  const logBox = el(`<div class="card"><h2>Registro da batalha</h2><div class="battle-log">
    ${battle.log.slice(-30).map(e => `<div><b>R${e.round}</b> ${esc(e.detail || e.type)}</div>`).join('') || '<div>Sem eventos ainda.</div>'}
  </div></div>`);
  app.appendChild(logBox);
}
