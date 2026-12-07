import { renderHome, renderCharacters, renderCampaign, renderArena, renderSummon, renderShop, renderMissions, renderSocial } from '../view/home.js';
import { toast } from '../util/format.js';

export async function showRoute(app, route) {
  try {
    switch (route) {
      case 'home': await renderHome(app); break;
      case 'characters': await renderCharacters(app); break;
      case 'campaign': await renderCampaign(app); break;
      case 'arena': await renderArena(app); break;
      case 'summon': await renderSummon(app); break;
      case 'shop': await renderShop(app); break;
      case 'missions': await renderMissions(app); break;
      case 'social': await renderSocial(app); break;
      default: await renderHome(app);
    }
  } catch (e) {
    toast(e.message || 'Erro ao carregar a tela');
    app.innerHTML = '<p>' + (e.message || 'Erro') + '</p>';
  }
}
