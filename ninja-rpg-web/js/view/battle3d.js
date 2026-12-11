/**
 * Batalha 3D (Three.js) — SOMENTE renderização.
 * O servidor continua sendo a única fonte da verdade: esta cena recebe o
 * estado (fighters/HP/turno) e os eventos do log (DAMAGE/HEAL/FAINT/...)
 * que o servidor já manda e apenas anima o replay. Nenhum dano, chakra ou
 * resultado é calculado aqui.
 *
 * Fallback 2D: se WebGL/Three/modelos falharem, mount* retorna null e a
 * tela segue com os cartões 2D de sempre (que nunca são removidos).
 * Assets vendados em vendor/ (sem CDN): Three.js r160 + KayKit CC0.
 */
import { ELEMENT_COLORS } from '../util/constants.js';

const MODEL_BY_NAME = {
  'Ren Kagura': 'knight',
  'Mira Sazanami': 'mage',
  'Sora Inazuma': 'rogue_hooded',
  'Dain Kurogane': 'barbarian',
};
const MODEL_BY_ELEMENT = {
  FOGO: 'barbarian', AGUA: 'mage', RAIO: 'rogue_hooded',
  TERRA: 'guardian', VENTO: 'rogue_hooded', SOMBRA: 'rogue_hooded',
};
const GEAR_BY_MODEL = {
  knight: [['sword_1handed', 'r'], ['shield_round', 'l']],
  mage: [['staff', 'r']],
  rogue_hooded: [['dagger', 'r'], ['dagger', 'l']],
  barbarian: [['axe_2handed', 'r']],
  guardian: [['sword_1handed', 'r'], ['shield_round', 'l']],
};
const SCALE = 0.93; // mesma escala uniforme medida no O Sistema

const wait = ms => new Promise(r => setTimeout(r, ms));

function modelFor(f) {
  return MODEL_BY_NAME[f.name] || MODEL_BY_ELEMENT[f.element] || 'knight';
}

async function loadLibs() {
  const THREE = await import('three');
  const { GLTFLoader } = await import('three/addons/loaders/GLTFLoader.js');
  return { THREE, GLTFLoader };
}

function webglOk() {
  try {
    const c = document.createElement('canvas');
    return !!(window.WebGLRenderingContext && (c.getContext('webgl2') || c.getContext('webgl')));
  } catch { return false; }
}

/** Cena base: arena dark-fantasy simples (chão, anel, pilares, névoa, partículas). */
function buildScene(THREE) {
  const scene = new THREE.Scene();
  scene.background = new THREE.Color(0x120c20);
  scene.fog = new THREE.Fog(0x120c20, 14, 30);
  const camera = new THREE.PerspectiveCamera(42, 16 / 9, 0.1, 100);
  camera.position.set(0, 4.6, 10.5);
  camera.lookAt(0, 1.1, 0);

  scene.add(new THREE.HemisphereLight(0xb9a7ff, 0x1a1026, 1.15));
  const key = new THREE.DirectionalLight(0xffe0b3, 2.2);
  key.position.set(5, 9, 6);
  key.castShadow = true;
  key.shadow.mapSize.set(1024, 1024);
  scene.add(key);
  const rim = new THREE.DirectionalLight(0x8b5cf6, 1.1);
  rim.position.set(-6, 5, -7);
  scene.add(rim);

  const ground = new THREE.Mesh(
    new THREE.CircleGeometry(7.2, 48),
    new THREE.MeshStandardMaterial({ color: 0x241a3d, roughness: 0.95 }),
  );
  ground.rotation.x = -Math.PI / 2;
  ground.receiveShadow = true;
  scene.add(ground);
  const ring = new THREE.Mesh(
    new THREE.RingGeometry(6.55, 6.85, 64),
    new THREE.MeshBasicMaterial({ color: 0xff7a1a, side: THREE.DoubleSide }),
  );
  ring.rotation.x = -Math.PI / 2;
  ring.position.y = 0.02;
  scene.add(ring);

  // Pilares com lanternas ao fundo (profundidade, sem custo de modelo).
  const pillarMat = new THREE.MeshStandardMaterial({ color: 0x2c2147, roughness: 0.9 });
  const lampMat = new THREE.MeshBasicMaterial({ color: 0xffb347 });
  for (const x of [-6.4, -3.2, 3.2, 6.4]) {
    const p = new THREE.Mesh(new THREE.BoxGeometry(0.55, 5.2, 0.55), pillarMat);
    p.position.set(x, 2.6, -5.4);
    scene.add(p);
    const lamp = new THREE.Mesh(new THREE.SphereGeometry(0.22, 12, 12), lampMat);
    lamp.position.set(x, 4.6, -5.0);
    scene.add(lamp);
    const glow = new THREE.PointLight(0xff9a3c, 6, 7);
    glow.position.copy(lamp.position);
    scene.add(glow);
  }

  // Partículas de chakra subindo.
  const N = 220;
  const pos = new Float32Array(N * 3);
  for (let i = 0; i < N; i++) {
    pos[i * 3] = (Math.random() - 0.5) * 13;
    pos[i * 3 + 1] = Math.random() * 5;
    pos[i * 3 + 2] = (Math.random() - 0.5) * 9 - 1;
  }
  const pgeo = new THREE.BufferGeometry();
  pgeo.setAttribute('position', new THREE.BufferAttribute(pos, 3));
  const particles = new THREE.Points(pgeo, new THREE.PointsMaterial({
    color: 0xc084fc, size: 0.055, transparent: true, opacity: 0.75,
  }));
  scene.add(particles);
  return { scene, camera, particles };
}

class Stage {
  constructor(container, THREE, GLTFLoader) {
    this.THREE = THREE;
    this.container = container;
    this.fighters = new Map(); // id -> {group, mixer, actions, label, ring, home, data}
    this.bursts = [];
    this.floaters = [];
    this.disposed = false;
    this.busy = false;

    const { scene, camera, particles } = buildScene(THREE);
    this.scene = scene; this.camera = camera; this.particles = particles;
    this.renderer = new THREE.WebGLRenderer({ antialias: true });
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    this.renderer.shadowMap.enabled = true;
    this.renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    container.appendChild(this.renderer.domElement);
    this.labelLayer = document.createElement('div');
    this.labelLayer.className = 'battle3d-labels';
    container.appendChild(this.labelLayer);
    this.loader = new GLTFLoader();

    this.resize = () => {
      const w = container.clientWidth || 640;
      const h = container.clientHeight || 360;
      this.renderer.setSize(w, h);
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
    };
    this.resize();
    this.ro = new ResizeObserver(this.resize);
    this.ro.observe(container);

    this.clock = new THREE.Clock();
    this.raf = 0;
    const loop = () => {
      if (this.disposed) return;
      // Saiu da tela (troca de rota): desmonta sozinho. (Só depois de já
      // ter entrado no DOM — a montagem acontece antes do append.)
      if (document.contains(this.renderer.domElement)) this.everConnected = true;
      else if (this.everConnected) { this.dispose(); return; }
      this.raf = requestAnimationFrame(loop);
      const dt = Math.min(this.clock.getDelta(), 0.05);
      const t = this.clock.elapsedTime;
      for (const f of this.fighters.values()) {
        f.mixer.update(dt);
        if (f.ring) {
          const s = f.isCurrent ? 1 + Math.sin(t * 5) * 0.12 : 1;
          f.ring.scale.set(s, s, 1);
        }
      }
      this.particles.rotation.y = t * 0.02;
      this.particles.position.y = Math.sin(t * 0.4) * 0.15;
      this.updateBursts(dt);
      this.updateLabels();
      this.renderer.render(scene, camera);
    };
    loop();
  }

  async addFighter(data, position, facingY, { enemy = false, showHp = true } = {}) {
    const THREE = this.THREE;
    const model = modelFor(data);
    // Cada lutador carrega sua própria instância do GLB: compartilhar a
    // mesma cena entre dois lutadores faria um "roubar" o modelo do outro
    // (SkeletonUtils não é vendado). O download fica no cache HTTP.
    const own = await this.loader.loadAsync(`vendor/characters/${model}.glb`);
    const group = new THREE.Group();
    const root = own.scene;
    root.scale.setScalar(SCALE);
    root.traverse(o => {
      if (o.isMesh) {
        o.castShadow = true;
        // Trava anti-branco (lição do O Sistema): sem mapa, roxo escuro.
        const mats = Array.isArray(o.material) ? o.material : [o.material];
        o.material = mats.map(m => {
          const c = m.clone();
          if (!c.map) c.color = new THREE.Color(0x241631);
          if (enemy) { c.color.multiplyScalar(0.72); c.emissive = new THREE.Color(0x330d12); }
          return c;
        });
        if (o.material.length === 1) o.material = o.material[0];
      }
    });
    group.add(root);
    group.position.copy(position);
    group.rotation.y = facingY;
    this.scene.add(group);

    // Arma na mão (handslotl/r após higienização do GLTFLoader).
    for (const [gear, side] of GEAR_BY_MODEL[model] || []) {
      try {
        const g = await this.loader.loadAsync(`vendor/characters/gear/${gear}.glb`);
        const bone = root.getObjectByName('handslot' + side) || root.getObjectByName('handslot.' + side);
        if (bone) { g.scene.scale.setScalar(1 / SCALE); bone.add(g.scene); }
      } catch { /* arma é cosmética */ }
    }

    const mixer = new THREE.AnimationMixer(root);
    const actions = {};
    for (const clip of own.animations) actions[clip.name] = mixer.clipAction(clip);
    const idle = actions.Idle;
    if (idle) idle.play();

    const ringColor = new THREE.Color(ELEMENT_COLORS[data.element] || '#c084fc');
    const ring = new THREE.Mesh(
      new THREE.RingGeometry(0.52, 0.64, 32),
      new THREE.MeshBasicMaterial({ color: enemy ? 0xf87171 : ringColor, side: THREE.DoubleSide, transparent: true, opacity: 0.9 }),
    );
    ring.rotation.x = -Math.PI / 2;
    ring.position.y = 0.03;
    group.add(ring);

    const label = document.createElement('div');
    label.className = 'battle3d-label' + (enemy ? ' enemy' : '');
    label.innerHTML = `<b></b>${showHp ? '<div class="battle3d-hp"><div></div></div>' : ''}`;
    label.querySelector('b').textContent = data.name;
    this.labelLayer.appendChild(label);

    const entry = {
      data, group, mixer, actions, label, ring,
      home: position.clone(), facingY, isCurrent: false, dead: false,
    };
    this.fighters.set(data.id, entry);
    this.syncLabel(entry);
    return entry;
  }

  syncLabel(entry) {
    const bar = entry.label.querySelector('.battle3d-hp > div');
    if (bar && entry.data.maxHp) {
      bar.style.width = Math.max(0, Math.min(100, (entry.data.hp / entry.data.maxHp) * 100)) + '%';
    }
    entry.label.classList.toggle('current', !!entry.isCurrent);
    entry.label.classList.toggle('dead', !!entry.dead);
  }

  updateLabels() {
    const THREE = this.THREE;
    const w = this.container.clientWidth, h = this.container.clientHeight;
    const v = new THREE.Vector3();
    for (const f of this.fighters.values()) {
      v.copy(f.group.position); v.y += 2.55;
      v.project(this.camera);
      f.label.style.left = ((v.x * 0.5 + 0.5) * w) + 'px';
      f.label.style.top = ((-v.y * 0.5 + 0.5) * h) + 'px';
    }
    const now = performance.now();
    this.floaters = this.floaters.filter(fl => {
      const age = (now - fl.born) / 1100;
      if (age >= 1) { fl.el.remove(); return false; }
      v.copy(fl.pos); v.y += age * 1.1; v.project(this.camera);
      fl.el.style.left = ((v.x * 0.5 + 0.5) * w) + 'px';
      fl.el.style.top = ((-v.y * 0.5 + 0.5) * h) + 'px';
      fl.el.style.opacity = String(1 - age);
      return true;
    });
  }

  playClip(entry, names, { loop = false } = {}) {
    const name = names.find(n => entry.actions[n]);
    if (!name) return 0;
    const action = entry.actions[name];
    const idle = entry.actions.Idle;
    action.reset();
    action.setLoop(loop ? this.THREE.LoopRepeat : this.THREE.LoopOnce, loop ? Infinity : 1);
    action.clampWhenFinished = !loop;
    if (idle && action !== idle) { idle.fadeOut(0.12); action.fadeIn(0.12); }
    action.play();
    if (!loop && idle) {
      const back = () => {
        entry.mixer.removeEventListener('finished', back);
        if (!entry.dead) { idle.reset().fadeIn(0.18).play(); }
      };
      entry.mixer.addEventListener('finished', back);
    }
    return action.getClip().duration * 1000;
  }

  burst(pos, colorHex, count = 42) {
    const THREE = this.THREE;
    const geo = new THREE.BufferGeometry();
    const arr = new Float32Array(count * 3);
    const vel = [];
    for (let i = 0; i < count; i++) {
      arr.set([pos.x, pos.y, pos.z], i * 3);
      vel.push(new THREE.Vector3((Math.random() - 0.5) * 3.4, Math.random() * 3 + 0.6, (Math.random() - 0.5) * 3.4));
    }
    geo.setAttribute('position', new THREE.BufferAttribute(arr, 3));
    const pts = new THREE.Points(geo, new THREE.PointsMaterial({
      color: colorHex, size: 0.11, transparent: true, opacity: 1,
    }));
    this.scene.add(pts);
    this.bursts.push({ pts, vel, born: performance.now() });
  }

  updateBursts(dt) {
    const now = performance.now();
    this.bursts = this.bursts.filter(b => {
      const age = (now - b.born) / 750;
      if (age >= 1) { this.scene.remove(b.pts); b.pts.geometry.dispose(); b.pts.material.dispose(); return false; }
      const attr = b.pts.geometry.getAttribute('position');
      for (let i = 0; i < b.vel.length; i++) {
        b.vel[i].y -= 5.5 * dt;
        attr.setXYZ(i,
          attr.getX(i) + b.vel[i].x * dt,
          Math.max(0.05, attr.getY(i) + b.vel[i].y * dt),
          attr.getZ(i) + b.vel[i].z * dt);
      }
      attr.needsUpdate = true;
      b.pts.material.opacity = 1 - age;
      return true;
    });
  }

  floater(pos, text, cls) {
    const el = document.createElement('div');
    el.className = 'battle3d-float ' + (cls || '');
    el.textContent = text;
    this.labelLayer.appendChild(el);
    this.floaters.push({ el, pos: pos.clone(), born: performance.now() });
  }

  async dash(entry, to, ms) {
    const from = entry.group.position.clone();
    const start = performance.now();
    await new Promise(resolve => {
      const step = () => {
        if (this.disposed) return resolve();
        const k = Math.min(1, (performance.now() - start) / ms);
        entry.group.position.lerpVectors(from, to, k * k * (3 - 2 * k));
        if (k < 1) requestAnimationFrame(step); else resolve();
      };
      step();
    });
  }

  /** Anima os eventos novos do servidor, em ordem. Só replay visual. */
  async playEvents(events) {
    if (this.busy) { /* fila simples: espera a animação atual */ while (this.busy && !this.disposed) await wait(60); }
    this.busy = true;
    try {
      for (const e of events || []) {
        if (this.disposed) break;
        const actor = this.fighters.get(e.actorId);
        const target = this.fighters.get(e.targetId);
        const elColor = new this.THREE.Color(ELEMENT_COLORS[actor?.data.element] || '#ffb347').getHex();
        if (e.type === 'DAMAGE' && actor && target) {
          const near = target.group.position.clone();
          near.x += actor.group.position.x < target.group.position.x ? -1.15 : 1.15;
          near.z = target.group.position.z;
          await this.dash(actor, near, 260);
          const dur = this.playClip(actor, ['Dualwield_Melee_Attack_Slice', '1H_Melee_Attack_Chop', '2H_Melee_Attack_Chop', 'Spellcast_Shoot']);
          await wait(Math.min(520, dur * 0.62 || 380));
          this.burst(target.group.position.clone().setY(1.3), elColor);
          this.playClip(target, ['Hit_A', 'Hit_B']);
          if (e.value) this.floater(target.group.position.clone().setY(2.2), '-' + e.value, 'dmg');
          await wait(340);
          await this.dash(actor, actor.home, 300);
        } else if (e.type === 'HEAL' && actor && target) {
          this.playClip(actor, ['Spellcasting', 'Spellcast_Long', 'Spellcast_Shoot']);
          await wait(420);
          this.burst(target.group.position.clone().setY(1.2), 0x4ade80);
          if (e.value) this.floater(target.group.position.clone().setY(2.2), '+' + e.value, 'heal');
          await wait(420);
        } else if ((e.type === 'BUFF' || e.type === 'DEBUFF' || e.type === 'STATUS_APPLY' || e.type === 'STATUS_SHIELD') && actor) {
          this.playClip(actor, ['Spellcast_Long', 'Spellcasting', 'Block']);
          const at = (target || actor).group.position.clone().setY(1.2);
          await wait(300);
          this.burst(at, e.type === 'DEBUFF' ? 0xa78bfa : 0xffd23f, 30);
          await wait(420);
        } else if (e.type === 'STATUS_BURN' && target) {
          this.burst(target.group.position.clone().setY(1.1), 0xf97316, 30);
          if (e.value) this.floater(target.group.position.clone().setY(2.2), '-' + e.value, 'dmg');
          this.playClip(target, ['Hit_B', 'Hit_A']);
          await wait(520);
        } else if (e.type === 'STATUS_STUN' && target) {
          this.floater(target.group.position.clone().setY(2.3), '💫 atordoado', 'stun');
          await wait(560);
        } else if (e.type === 'FAINT' && target) {
          target.dead = true;
          this.playClip(target, ['Death_A', 'Death_B']);
          this.syncLabel(target);
          await wait(750);
        }
        // BATTLE_START/BATTLE_END/PASS: sem animação própria.
      }
    } finally { this.busy = false; }
  }

  /** Sincroniza HP/turno/mortes com o estado do servidor. */
  update(battle) {
    for (const f of battle.fighters) {
      const entry = this.fighters.get(f.id);
      if (!entry) continue;
      entry.data = f;
      entry.isCurrent = f.id === battle.currentActorId && !battle.finished;
      if (!f.alive && !entry.dead) {
        entry.dead = true;
        this.playClip(entry, ['Death_A', 'Death_B']);
      }
      if (f.alive && entry.dead) { entry.dead = false; this.playClip(entry, ['Idle'], { loop: true }); }
      if (entry.ring) entry.ring.material.color.set(entry.isCurrent ? 0xffd23f : (f.team === 'B' ? 0xf87171 : (ELEMENT_COLORS[f.element] || '#c084fc')));
      this.syncLabel(entry);
    }
  }

  dispose() {
    if (this.disposed) return;
    this.disposed = true;
    cancelAnimationFrame(this.raf);
    this.ro.disconnect();
    this.renderer.dispose();
    this.renderer.domElement.remove();
    this.labelLayer.remove();
    this.scene.traverse(o => {
      if (o.geometry) o.geometry.dispose();
      const mats = Array.isArray(o.material) ? o.material : (o.material ? [o.material] : []);
      mats.forEach(m => { if (m.map) m.map.dispose(); m.dispose(); });
    });
  }
}

function positions(THREE, count, side) {
  const x = side === 'A' ? -3.3 : 3.3;
  const zs = count <= 1 ? [0] : count === 2 ? [-1.15, 1.15] : count === 3 ? [-1.9, 0, 1.9] : [-2.55, -0.85, 0.85, 2.55];
  return zs.slice(0, count).map(z => new THREE.Vector3(x, 0, z));
}

/**
 * Monta a batalha 3D. Retorna o Stage (update/playEvents/dispose) ou null
 * se o 3D não for possível neste aparelho — aí vale o fallback 2D.
 */
export async function mountBattle3D(container, battle) {
  if (!webglOk()) return null;
  let stage;
  try {
    const { THREE, GLTFLoader } = await loadLibs();
    stage = new Stage(container, THREE, GLTFLoader);
    const teamA = battle.fighters.filter(f => f.team === 'A');
    const teamB = battle.fighters.filter(f => f.team === 'B');
    const posA = positions(THREE, teamA.length, 'A');
    const posB = positions(THREE, teamB.length, 'B');
    await Promise.all([
      ...teamA.map((f, i) => stage.addFighter(f, posA[i], Math.PI / 2)),
      ...teamB.map((f, i) => stage.addFighter(f, posB[i], -Math.PI / 2, { enemy: true })),
    ]);
    stage.update(battle);
    return stage;
  } catch (err) {
    console.warn('Batalha 3D indisponível, usando 2D:', err);
    if (stage) stage.dispose();
    return null;
  }
}

/** Time em 3D na tela principal (só Idle + nome). Null = fallback 2D. */
export async function mountTeam3D(container, characters) {
  if (!webglOk() || !characters.length) return null;
  let stage;
  try {
    const { THREE, GLTFLoader } = await loadLibs();
    stage = new Stage(container, THREE, GLTFLoader);
    stage.camera.position.set(0, 3.4, 8.6);
    stage.camera.lookAt(0, 1.15, 0);
    const team = characters.slice(0, 4);
    const xs = team.length <= 1 ? [0] : team.length === 2 ? [-1.4, 1.4]
      : team.length === 3 ? [-2.4, 0, 2.4] : [-3.3, -1.1, 1.1, 3.3];
    await Promise.all(team.map((c, i) => stage.addFighter(
      { id: 'home:' + c.playerCharacterId, name: c.name, element: c.element },
      new THREE.Vector3(xs[i], 0, i % 2 ? 0.35 : -0.15),
      (i - (team.length - 1) / 2) * -0.14,
      { showHp: false },
    )));
    return stage;
  } catch (err) {
    console.warn('Time 3D indisponível, usando 2D:', err);
    if (stage) stage.dispose();
    return null;
  }
}
