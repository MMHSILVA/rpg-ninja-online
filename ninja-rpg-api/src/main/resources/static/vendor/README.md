# Assets 3D vendados — vendor/

Nada aqui depende de CDN: o jogo carrega Three.js e os modelos do próprio
app (mesmo padrão do O Sistema), para funcionar no celular sem download
externo.

- `three.module.js` — Three.js r160 (MIT, © Three.js Authors).
- `loaders/GLTFLoader.js`, `utils/BufferGeometryUtils.js` — exemplos
  oficiais do Three.js r160 (MIT). O importmap em `index.html` resolve o
  especificador `three` que eles importam.
- `characters/*.glb` e `characters/gear/*.glb` — KayKit Character Pack:
  Adventurers, de Kay Lousberg
  (https://github.com/KayKit-Game-Assets/KayKit-Character-Pack-Adventures-1.0),
  licença **CC0 1.0 Universal** (domínio público; cópia em
  `characters/LICENSE.txt`). Arquivos reaproveitados da cópia já vendada no
  O Sistema (texturas recoloridas, clips reduzidos a Idle/ataque/hit/morte).

Modelos por herói (em `js/view/battle3d.js`): Ren Kagura → knight,
Mira Sazanami → mage, Sora Inazuma → rogue_hooded, Dain Kurogane →
barbarian. Demais personagens/inimigos usam o modelo do elemento, com
tint escuro avermelhado para o time inimigo.
