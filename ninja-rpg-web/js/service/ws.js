import { toast } from '../util/format.js';

/** Cliente WebSocket STOMP: só notificações (/user/queue/events). Sem ele, o jogo funciona igual. */
let stomp = null;

export function connectWs(onEvent) {
  if (typeof SockJS === 'undefined' || typeof Stomp === 'undefined') return;
  try {
    // Mesma origem: o front é servido pelo próprio Spring (static/), então o
    // WebSocket usa o host atual (http em dev, https em produção).
    const proto = window.location.protocol === 'https:' ? 'https' : 'http';
    const socket = new SockJS(proto + '://' + window.location.host + '/ws');
    stomp = Stomp.over(socket);
    stomp.debug = null;
    stomp.connect({}, () => {
      stomp.subscribe('/user/queue/events', (msg) => {
        try {
          const data = JSON.parse(msg.body);
          toast('🔔 ' + (data.type || 'Notificação'));
          if (onEvent) onEvent(data);
        } catch { /* ignora */ }
      });
    });
  } catch { /* sem WebSocket: segue sem notificações */ }
}

export function disconnectWs() {
  try { if (stomp) stomp.disconnect(); } catch { /* ignora */ }
  stomp = null;
}
