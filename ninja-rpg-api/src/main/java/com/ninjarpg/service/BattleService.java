package com.ninjarpg.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ninjarpg.config.NotificationService;
import com.ninjarpg.domain.combat.*;
import com.ninjarpg.domain.enums.BattleType;
import com.ninjarpg.domain.model.*;
import com.ninjarpg.dto.ActionRequest;
import com.ninjarpg.dto.BattleStateDto;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

/** Batalhas PvE: o servidor monta os times, resolve cada ação e guarda log + seed (replay). */
@Service
public class BattleService {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final BattleRepository battles;
    private final PlayerCharacterRepository playerCharacters;
    private final GameCharacterRepository characters;
    private final JutsuRepository jutsus;
    private final CampaignStageRepository stages;
    private final StageProgressRepository stageProgress;
    private final WalletService wallet;
    private final ProgressionService progression;
    private final MissionService missions;
    private final NotificationService notifications;
    private final BattleEngine engine = new BattleEngine();

    public BattleService(BattleRepository battles, PlayerCharacterRepository playerCharacters,
                         GameCharacterRepository characters, JutsuRepository jutsus, CampaignStageRepository stages,
                         StageProgressRepository stageProgress, WalletService wallet, ProgressionService progression,
                         MissionService missions, NotificationService notifications) {
        this.battles = battles; this.playerCharacters = playerCharacters; this.characters = characters;
        this.jutsus = jutsus; this.stages = stages; this.stageProgress = stageProgress;
        this.wallet = wallet; this.progression = progression; this.missions = missions; this.notifications = notifications;
    }

    public Map<Long, JutsuSpec> jutsuCatalog() {
        Map<Long, JutsuSpec> map = new HashMap<>();
        for (Jutsu j : jutsus.findAll()) {
            map.put(j.getId(), new JutsuSpec(j.getId(), j.getName(), j.getType(), j.getElement(), j.getPower(),
                    j.getChakraCost(), j.getCooldown(), j.getTargetType(),
                    j.getStatusType() == null ? com.ninjarpg.domain.enums.StatusType.NONE : j.getStatusType(),
                    j.getStatusMagnitude(), j.getStatusDuration()));
        }
        return map;
    }

    public static Fighter fighterFromCatalog(GameCharacter gc, int level, String id, String team) {
        int l = level - 1;
        return new Fighter(id, gc.getName(), team, gc.getElement(),
                gc.getBaseHp() + 28 * l, gc.getBaseChakra() + 6 * l,
                gc.getBaseAttack() + 4 * l, gc.getBaseDefense() + 3 * l, gc.getBaseSpeed() + 2 * l);
    }

    @Transactional
    public BattleStateDto startPve(Long userId, Long stageId) {
        CampaignStage stage = stages.findById(stageId)
                .orElseThrow(() -> new ApiException("FASE_NAO_ENCONTRADA", "Fase não encontrada", HttpStatus.NOT_FOUND));
        if (stage.getRequiredStageId() != null && stageProgress.findById(new StageProgress.StageProgressId(userId, stage.getRequiredStageId())).isEmpty()) {
            throw new ApiException("FASE_BLOQUEADA", "Complete a fase anterior para desbloquear esta");
        }
        List<PlayerCharacter> team = playerCharacters.findByUserIdAndTeamSlotIsNotNullOrderByTeamSlotAsc(userId);
        if (team.isEmpty()) throw new ApiException("TIME_VAZIO", "Monte seu time antes de lutar");
        List<Fighter> teamA = team.stream()
                .map(pc -> {
                    var s = progression.finalStats(pc);
                    return new Fighter("P:" + pc.getId(), pc.getCharacter().getName(), "A", pc.getCharacter().getElement(),
                            s.hp(), s.chakra(), s.attack(), s.defense(), s.speed());
                }).toList();
        List<Fighter> teamB = parseEnemyTeam(stage.getEnemyTeam());
        long seed = new SecureRandom().nextLong();
        BattleState state = engine.startBattle(new ArrayList<>(teamA), new ArrayList<>(teamB), seed);
        Battle battle = battles.save(Battle.builder().id(UUID.randomUUID()).type(BattleType.PVE)
                .attackerId(userId).stageId(stageId).rngSeed(seed).state(BattleStateCodec.toJson(state))
                .log(BattleStateCodec.logToJson(state)).build());
        return toDto(battle.getId().toString(), state);
    }

    public List<Fighter> parseEnemyTeam(String enemyTeamJson) {
        try {
            List<Fighter> out = new ArrayList<>();
            JsonNode arr = MAPPER.readTree(enemyTeamJson);
            int i = 0;
            for (JsonNode n : arr) {
                GameCharacter gc = characters.findById(n.get("characterId").asLong())
                        .orElseThrow(() -> new ApiException("CATALOGO_INCOMPLETO", "Personagem inimigo não encontrado no catálogo"));
                out.add(fighterFromCatalog(gc, n.get("level").asInt(1), "E:" + gc.getId() + ":" + i, "B"));
                i++;
            }
            return out;
        } catch (ApiException e) { throw e; }
        catch (Exception e) { throw new ApiException("FASE_INVALIDA", "Time inimigo da fase inválido"); }
    }

    @Transactional
    public BattleStateDto applyAction(Long userId, UUID battleId, ActionRequest req) {
        Battle battle = battles.findById(battleId)
                .orElseThrow(() -> new ApiException("BATALHA_NAO_ENCONTRADA", "Batalha não encontrada", HttpStatus.NOT_FOUND));
        if (!battle.getAttackerId().equals(userId)) throw new ApiException("BATALHA_DE_OUTRO_JOGADOR", "Esta batalha não é sua", HttpStatus.FORBIDDEN);
        if (battle.getType() != BattleType.PVE) throw new ApiException("BATALHA_PVP", "Batalhas PvP são resolvidas no servidor");
        BattleState state = BattleStateCodec.fromJson(battle.getState());
        Map<Long, JutsuSpec> catalog = jutsuCatalog();
        engine.applyAction(state, new BattleEngine.Action(req.actorId(), req.jutsuId(), req.targetId(), req.actionSeq()), catalog);
        // Turnos inimigos (time B) são jogados pela IA no servidor, até voltar a vez do jogador.
        autoPlayEnemyTurns(state, catalog);
        battle.setState(BattleStateCodec.toJson(state));
        battle.setLog(BattleStateCodec.logToJson(state));
        if (state.finished) {
            battle.setResult(state.result);
            finishPve(userId, battle, state);
        }
        battles.save(battle);
        return toDto(battle.getId().toString(), state);
    }

    private void finishPve(Long userId, Battle battle, BattleState state) {
        boolean won = "A".equals(state.winnerTeam);
        CampaignStage stage = stages.findById(battle.getStageId()).orElse(null);
        if (won && stage != null) {
            int fainted = (int) state.fighters.stream().filter(f -> f.team.equals("A") && !f.isAlive()).count();
            int totalHp = state.fighters.stream().filter(f -> f.team.equals("A")).mapToInt(f -> f.maxHp).sum();
            int curHp = state.fighters.stream().filter(f -> f.team.equals("A")).mapToInt(f -> f.hp).sum();
            double pct = totalHp == 0 ? 0 : (double) curHp / totalHp;
            int stars = fainted == 0 ? 3 : pct >= 0.5 ? 2 : 1;
            var id = new StageProgress.StageProgressId(userId, stage.getId());
            var prog = stageProgress.findById(id).orElse(StageProgress.builder().userId(userId).stageId(stage.getId()).stars(0).build());
            prog.setStars(Math.max(prog.getStars(), stars));
            prog.setClearedAt(Instant.now());
            stageProgress.save(prog);
            wallet.gainGold(userId, stage.getRewardGold(), "Recompensa fase " + stage.getName(), "pve:" + battle.getId());
            // XP dividido entre os membros do time
            List<PlayerCharacter> team = playerCharacters.findByUserIdAndTeamSlotIsNotNullOrderByTeamSlotAsc(userId);
            for (PlayerCharacter pc : team) {
                pc.setXp(pc.getXp() + stage.getRewardXp());
                while (pc.getXp() >= progression.xpToNext(pc.getLevel())) {
                    pc.setXp(pc.getXp() - progression.xpToNext(pc.getLevel()));
                    pc.setLevel(pc.getLevel() + 1);
                    notifications.notifyUser(userId, "LEVEL_UP", Map.of("characterId", pc.getId(), "level", pc.getLevel()));
                }
                playerCharacters.save(pc);
            }
            missions.recordProgress(userId, "WIN_BATTLES", 1);
            missions.recordProgress(userId, "CLEAR_STAGES", 1);
        }
        notifications.notifyUser(userId, "BATTLE_FINISHED", Map.of("battleId", battle.getId().toString(), "won", won, "result", state.result));
    }

    /** IA inimiga do PvE: cada lutador do time B usa o ataque de maior poder que pode pagar; sem chakra, passa a vez. */
    private void autoPlayEnemyTurns(BattleState state, Map<Long, JutsuSpec> catalog) {
        // Mapa jutsu -> personagem do catálogo (1 consulta, fora do laço).
        Map<Long, Long> jutsuOwner = new HashMap<>();
        for (Jutsu j : jutsus.findAll()) jutsuOwner.put(j.getId(), j.getCharacter().getId());
        int guard = 0;
        while (!state.finished && guard++ < 100) {
            Fighter current = state.currentFighter();
            if (current == null || current.team.equals("A")) return;
            // Jutsus do próprio personagem inimigo: id do lutador é E:<characterId>:<índice>.
            long charId = 0;
            try { charId = Long.parseLong(current.id.split(":")[1]); } catch (Exception ignored) { }
            final long cid = charId;
            List<JutsuSpec> options = catalog.values().stream()
                    .filter(j -> jutsuOwner.getOrDefault(j.id(), -1L) == cid)
                    .filter(j -> j.chakraCost() <= current.chakra && current.cooldowns.getOrDefault(j.id(), 0) == 0)
                    .toList();
            JutsuSpec chosen = options.stream()
                    .filter(j -> j.type() == com.ninjarpg.domain.enums.JutsuType.HEAL && current.hp < current.maxHp * 0.4)
                    .findFirst()
                    .orElse(options.stream().filter(j -> j.type() == com.ninjarpg.domain.enums.JutsuType.ATTACK)
                            .max(Comparator.comparingInt(JutsuSpec::power)).orElse(options.get(0)));
            List<Fighter> targets = state.fighters.stream().filter(f -> !f.team.equals(current.team) && f.isAlive()).toList();
            List<Fighter> allies = state.fighters.stream().filter(f -> f.team.equals(current.team) && f.isAlive()).toList();
            String targetId;
            if (chosen.targetType() == com.ninjarpg.domain.enums.TargetType.SELF) targetId = current.id;
            else if (chosen.type() == com.ninjarpg.domain.enums.JutsuType.HEAL || chosen.type() == com.ninjarpg.domain.enums.JutsuType.BUFF)
                targetId = allies.stream().min(Comparator.comparingDouble(f -> (double) f.hp / f.maxHp)).map(f -> f.id).orElse(current.id);
            else targetId = targets.isEmpty() ? null : targets.get(state.rng.nextInt(targets.size())).id;
            try {
                engine.applyAction(state, new BattleEngine.Action(current.id, chosen.id(), targetId, state.expectedSeq), catalog);
            } catch (Exception e) { engine.passTurn(state); }
        }
    }

    public BattleStateDto getBattle(Long userId, UUID battleId) {
        Battle battle = battles.findById(battleId)
                .orElseThrow(() -> new ApiException("BATALHA_NAO_ENCONTRADA", "Batalha não encontrada", HttpStatus.NOT_FOUND));
        if (!battle.getAttackerId().equals(userId) && !Objects.equals(battle.getDefenderId(), userId))
            throw new ApiException("BATALHA_DE_OUTRO_JOGADOR", "Esta batalha não é sua", HttpStatus.FORBIDDEN);
        return toDto(battle.getId().toString(), BattleStateCodec.fromJson(battle.getState()));
    }

    public List<Map<String, Object>> replay(Long userId, UUID battleId) {
        Battle battle = battles.findById(battleId)
                .orElseThrow(() -> new ApiException("BATALHA_NAO_ENCONTRADA", "Batalha não encontrada", HttpStatus.NOT_FOUND));
        if (!battle.getAttackerId().equals(userId) && !Objects.equals(battle.getDefenderId(), userId))
            throw new ApiException("BATALHA_DE_OUTRO_JOGADOR", "Esta batalha não é sua", HttpStatus.FORBIDDEN);
        try {
            List<Map<String, Object>> out = new ArrayList<>();
            for (JsonNode n : MAPPER.readTree(battle.getLog())) {
                Map<String, Object> m = new HashMap<>();
                n.fields().forEachRemaining(e -> m.put(e.getKey(), e.getValue().asText()));
                out.add(m);
            }
            return out;
        } catch (Exception e) { throw new ApiException("REPLAY_INVALIDO", "Log da batalha inválido"); }
    }

    public static BattleStateDto toDto(String battleId, BattleState state) {
        List<Map<String, Object>> fighters = state.fighters.stream().map(f -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", f.id); m.put("name", f.name); m.put("team", f.team); m.put("element", f.element.name());
            m.put("hp", f.hp); m.put("maxHp", f.maxHp); m.put("chakra", f.chakra); m.put("maxChakra", f.maxChakra);
            m.put("attack", f.attack); m.put("defense", f.defense); m.put("speed", f.speed);
            m.put("shield", f.shield); m.put("alive", f.isAlive());
            m.put("statuses", f.statuses.keySet().stream().map(Enum::name).toList());
            m.put("cooldowns", f.cooldowns);
            return m;
        }).toList();
        List<Map<String, Object>> log = state.log.stream().map(e -> {
            Map<String, Object> m = new HashMap<>();
            m.put("round", e.round()); m.put("seq", e.seq()); m.put("type", e.type());
            m.put("actorId", e.actorId()); m.put("targetId", e.targetId());
            m.put("jutsuName", e.jutsuName()); m.put("value", e.value()); m.put("detail", e.detail());
            return m;
        }).toList();
        Fighter current = state.currentFighter();
        return new BattleStateDto(battleId, state.round, state.expectedSeq, state.comboCount,
                state.finished, state.winnerTeam, current == null ? null : current.id, fighters, log);
    }
}
