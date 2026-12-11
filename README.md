# RPG Ninja Online (MVP) — Continente de Kairen

RPG de navegador por turnos, com campanha PvE e arena PvP assíncrona.
Universo **100% original** (sem marcas de terceiros): o continente de
**Kairen**, com 6 vilas — Vila da Brasa Ardente (Fogo), Vila da Maré
Serena (Água), Vila do Pico do Trovão (Raio), Vila da Rocha Silenciosa
(Terra), Vila do Vento Cortante (Vento) e Vila do Véu Sombrio (Sombra).

Decisões do projeto (Marcelo, 2026-12-07): time de **4 personagens
(1 principal + 3 secundários)**, combate por **ação individual com
combos** (+10% de dano por acerto consecutivo no mesmo alvo, máx.
+50%), moedas **ouro + gemas** (gratuitas e premium; compra real de
gemas fica fora desta entrega).

Arquitetura (ver `../user/files/Arquitetura___RPG_Ninja_Online__MVP___1__0_dp2x.pdf`):
back-end Java 21 + Spring Boot 3.3.5, PostgreSQL + Flyway, JWT
(2 h + refresh rotativo de 7 dias), WebSocket STOMP só para
notificações, front-end em HTML/CSS/JavaScript puro (ES modules).
O servidor é a única fonte de verdade: o cliente nunca calcula dano,
chakra ou resultado. O motor de combate (`BattleEngine`) é Java puro,
sem Spring nem banco, e é coberto por testes unitários.

## Estrutura

```
ninja-rpg/
├── ninja-rpg-api/   # Spring Boot: controller → service → repository
│   ├── pom.xml
│   └── src/main/{java/com/ninjarpg,resources/{application.yml,db/migration}}
│       # migrações: V1__schema.sql, V2__seed_catalog.sql, V3__seed_passives_talents.sql
├── ninja-rpg-web/   # front estático: index.html, css/, js/ (model/view/controller/service)
└── tools/
    ├── fetch-deps.py        # baixa dependências Maven via curl (bootstrap offline)
    └── offline-bootstrap.py # roda `mvn -o <goal>` baixando via curl o que faltar
```

## Como rodar (produção / normal)

Pré-requisitos: Java 21, Maven 3.9+, PostgreSQL 14+ com um banco
vazio (ex.: `ninja_rpg`, usuário `ninja`).

```bash
# 1. Banco (exemplo)
createdb ninja_rpg

# 2. API — as variáveis têm padrão para localhost, troque em produção
export DB_URL=jdbc:postgresql://localhost:5432/ninja_rpg
export DB_USER=ninja DB_PASSWORD=ninja
export JWT_SECRET='troque-por-um-segredo-com-ao-menos-32-caracteres'
cd ninja-rpg-api
mvn spring-boot:run        # ou: mvn package -DskipTests && java -jar target/ninja-rpg-api-1.0.0.jar
# API em http://localhost:8080/api/v1  (Flyway cria o schema e o seed sozinho)

# 3. Front — sirva a pasta ninja-rpg-web num servidor estático qualquer
cd ../ninja-rpg-web
python3 -m http.server 8000
# abra http://localhost:8000 — o front chama http://localhost:8080/api/v1
```

Cadastro dá os 4 personagens iniciais (Ren Kagura — principal —,
Mira Sazanami, Sora Inazuma e Dain Kurogane), 500 de ouro e 50 gemas.

## Como rodar os testes

```bash
cd ninja-rpg-api
mvn test
```

## Como compilar/testar neste sandbox (rede do Java bloqueada)

Neste ambiente o Maven **não** consegue baixar dependências direto
(o sandbox bloqueia TCP direto de processos Java; só `curl`/Python
alcançam a rede, via proxy). O caminho que funciona:

```bash
source ~/tools/env.sh   # Java 21.0.13.1 + Maven 3.9.9 em ~/tools/
cd ~/workspace/ninja-rpg
python3 tools/fetch-deps.py                 # baixa tudo via curl p/ ~/.m2/repository
python3 tools/offline-bootstrap.py test     # roda `mvn -o test`, baixando via curl o que faltar
```

Detalhe: o Maven (Java) usa `user.home=/root`, então o repositório
local precisa ser apontado explicitamente —
`-Dmaven.repo.local=/home/hatch/.m2/repository` (o script já faz
isso). Não é preciso mudar nenhuma permissão do app.

## Verificado em 2026-12-07 (offline, sem Postgres)

- `mvn -o compile`: **BUILD SUCCESS** (após 2 correções de código:
  imports do Bucket4j 8.x são `io.github.bucket4j`, não
  `com.bucket4j`; coluna `key` da tabela `idempotency_keys` renomeada
  para `idempotency_key` — `key` é palavra reservada no H2).
- `mvn -o test` (do zero): **BUILD SUCCESS — 19 testes, 0 falhas**
  (`BattleEngineTest` 14, `CombatSupportTest` 4, `ApiIntegrationTest`
  1, com H2; sem Docker/Testcontainers nesta VM).
- `mvn -o package`: **BUILD SUCCESS** — `target/ninja-rpg-api-1.0.0.jar`.
- **Smoke test ao vivo com H2** (API subida na porta 8080, seed V2
  carregado): registro **201** (token JWT, 500 ouro, 50 gemas),
  login **200**, `GET /characters` (4 iniciais com jutsus),
  `GET /campaign/stages` (8 fases, 1ª liberada),
  `POST /battles/pve` (batalha criada, 1º a agir: Sora, maior
  velocidade), `POST /battles/{id}/actions` (dano aplicado, chakra e
  cooldown consumidos, IA inimiga reagiu, turno avançou) e
  `GET /arena/opponents` (**200**, lista vazia — só havia 1 usuário).

## O que ainda falta / ressalvas

- **Postgres real nunca foi testado aqui** (não está instalado nesta
  VM e o `apt` travou): as migrações V1–V3 foram validadas no H2 em
  modo PostgreSQL apenas até onde o H2 aceita — a V2 usa
  `SELECT setval(...)` e a V3 usa bloco `DO $$ ... $$` (PL/pgSQL),
  que são específicos do Postgres e **não** rodam no H2. Em Postgres
  elas devem funcionar, mas isso precisa de um teste com Postgres de
  verdade antes de qualquer deploy.
- O teste de integração (`ApiIntegrationTest`) usa H2 com
  `ddl-auto: create-drop` e Flyway desligado; o seed do catálogo não
  é carregado nele.
- Front é funcional, mas simples (sem arte final): login/cadastro,
  personagens/time, campanha, batalha por turnos, arena, invocação,
  loja, missões, clã/amigos e notificações WebSocket. Ele carrega
  SockJS/STOMP de CDN (jsdelivr); sem internet no navegador, as
  notificações não conectam (o resto funciona).
- Sem deploy feito. Compra real de gemas, moderação/denúncia e
  balanceamento fino ficam para depois do MVP.
- Segredo JWT padrão em `application.yml` é só para desenvolvimento:
  **troque `JWT_SECRET` em produção**.

## Batalha 3D (2026-12-11, local — aguardando aprovação p/ deploy)

- Cena Three.js r160 vendada (`vendor/`, sem CDN) + modelos KayKit CC0
  reaproveitados do O Sistema: Ren → knight, Mira → mage, Sora →
  rogue_hooded, Dain → barbarian; demais/inimigos pelo elemento, com
  tint escuro no time inimigo. Armas nas mãos, arena com pilares,
  lanternas, névoa e partículas, etiquetas HTML com nome/HP e anel
  dourado no lutador da vez.
- **Só renderização**: o replay anima os eventos que o servidor já
  devolve no log da batalha (DAMAGE/HEAL/BUFF/DEBUFF/STATUS_*/FAINT);
  nenhum dano/resultado é calculado no cliente. Back-end intocado,
  exceto liberar `/vendor/**` e `/preview-3d.html` como estáticos no
  `SecurityConfig` (sem isso os modelos dariam 403).
- **Fallback 2D**: botão 3D/2D na tela de batalha (preferência salva);
  se WebGL/modelos falharem, os cartões 2D seguem como sempre. O time
  também aparece em 3D na tela principal (some se falhar).
- Prévia sem servidor: `preview-3d.html` (botões simulam os turnos).
- Verificado: `mvn -o test` **19 testes, 0 falhas**; imports JS e
  assets conferidos; app local (H2) servindo `/`, `/preview-3d.html`,
  `/vendor/three.module.js`, GLB e `battle3d.js` com 200. Sem
  Chromium nesta VM: **a cena ainda não foi vista renderizada** —
  precisa do olhar do Marcelo na prévia antes do deploy.
