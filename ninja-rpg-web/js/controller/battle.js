import { renderBattle } from '../view/battle.js';
import { api } from '../service/api.js';
import { setCharacters } from '../model/state.js';

export async function showBattle(app, battleId) {
  // Garante os jutsus do time carregados (a tela de batalha usa os jutsus do personagem atual).
  try { setCharacters(await api.get('/characters')); } catch { /* segue sem */ }
  await renderBattle(app, battleId);
}
