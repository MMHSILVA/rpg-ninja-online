/** Estado local (model): sessão, time, batalha atual. O cliente nunca calcula dano/chakra/resultado. */
export const state = {
  user: null, // {userId, username, gold, freeGems, premiumGems}
  characters: [],
  battle: null, // BattleStateDto do servidor
  route: 'home',
};

export function setUser(u) { state.user = u; }
export function setCharacters(list) { state.characters = list; }
export function setBattle(b) { state.battle = b; }
