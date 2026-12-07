package com.ninjarpg.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ninjarpg.config.NotificationService;
import com.ninjarpg.domain.combat.BattleEngine;
import com.ninjarpg.domain.combat.BattleState;
import com.ninjarpg.domain.combat.Fighter;
import com.ninjarpg.domain.combat.JutsuSpec;
import com.ninjarpg.domain.enums.BattleType;
import com.ninjarpg.domain.enums.JutsuType;
import com.ninjarpg.domain.enums.TargetType;
import com.ninjarpg.domain.model.*;
import com.ninjarpg.dto.BattleStateDto;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.*;

/** Arena PvP assíncrona: defesa fixa, sorteio de oponentes por rating, batalha resolvida no servidor. */
@Service
public class ArenaService {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final ArenaProfileRepository profiles;
    private final PlayerCharacterRepository playerCharacters;
    private final PlayerJutsuRepository playerJutsus;
    private final BattleRepository battles;
    private final UserRepository users;
    private final BattleService battleService;
    private final ProgressionService progression;
    private final NotificationService notifications;
    private final BattleEngine engine = new BattleEngine();

    public ArenaService(ArenaProfileRepository profiles, PlayerCharacterRepository playerCharacters,
                        PlayerJutsuRepository playerJutsus, BattleRepository battles, UserRepository users,
                        BattleService battleService, ProgressionService progression,
                        NotificationService notifications) {
        this.profiles = profiles; this.playerCharacters = playerCharacters; this.playerJutsus = playerJutsus;
        this.battles = battles; this.users = users; this.battleService = battleService;
        this.progression = progression; this.notifications = notifications;
    }

    public List<Map<String, Object>> opponents(Long userId) {
        ArenaProfile mine = profiles.findById(userId)
                .orElseThrow(() -> new ApiException("ARENA_NAO_ENCONTRADA", "Perfil de arena não encontrado", HttpStatus.NOT_FOUND));
        List<ArenaProfile> others = profiles.findByUserIdNot(userId);
        others.sort(Comparator.comparingInt(p -> Math.abs(p.getRating() - mine.getRating())));
        return others.stream().limit(3).map(p -> {
            User u = users.findById(p.getUserId()).orElse(null);
            Map<String, Object> m = new HashMap<>();
            m.put("userId", p.getUserId());
            m.put("username", u == null ? "?" : u.getUsername());
            m.put("rating", p.getRating()); m.put("wins", p.getWins()); m.put("losses", p.getLosses());
            return m;
        }).toList();
    }

    @Transactional
    public void setDefenseTeam(Long userId, List<Long> playerCharacterIds) {
        if (playerCharacterIds == null || playerCharacterIds.isEmpty() || playerCharacterIds.size() > ProgressionService.TEAM_SIZE)
            throw new ApiException("TIME_INVALIDO", "Time de defesa precisa de 1 a 4 personagens");
        for (Long id : playerCharacterIds) {
            var pc = playerCharacters.findById(id).orElseThrow(() -> new ApiException("PERSONAGEM_NAO_ENCONTRADO", "Personagem não encontrado", HttpStatus.NOT_FOUND));
            if (!pc.getUser().getId().equals(userId)) throw new ApiException("PERSONAGEM_DE_OUTRO_JOGADOR", "Personagem não pertence a você", HttpStatus.FORBIDDEN);
        }
        ArenaProfile p = profiles.findById(userId).orElse(ArenaProfile.builder().userId(userId).rating(1000).build());
        try { p.setDefenseTeam(MAPPER.writeValueAsString(playerCharacterIds)); } catch (Exception e) { throw new ApiException("TIME_INVALIDO", "Time inválido"); }
        profiles.save(p);
    }

    private Fighter toFighter(PlayerCharacter pc, String team, String prefix) {
        var s = progression.finalStats(pc);
        return new Fighter(prefix + pc.getId(), pc.getCharacter().getName(), team, pc.getCharacter().getElement(),
                s.hp(), s.chakra(), s.attack(), s.defense(), s.speed());
    }

    private List<JutsuSpec> jutsusOf(PlayerCharacter pc) {
        return playerJutsus.findByPlayerCharacterId(pc.getId()).stream()
                .map(pj -> {
                    Jutsu j = pj.getJutsu();
                    return new JutsuSpec(j.getId(), j.getName(), j.getType(), j.getElement(), j.getPower(),
                            j.getChakraCost(), j.getCooldown(), j.getTargetType(),
                            j.getStatusType() == null ? com.ninjarpg.domain.enums.StatusType.NONE : j.getStatusType(),
                            j.getStatusMagnitude(), j.getStatusDuration());
                }).toList();
    }

    private List<Long> parseDefenseTeam(ArenaProfile p) {
        try {
            if (p.getDefenseTeam() == null) return List.of();
            return MAPPER.readValue(p.getDefenseTeam(), new TypeReference<List<Long>>() {});
        } catch (Exception e) { return List.of(); }
    }

    @Transactional
    public BattleStateDto attack(Long userId, Long opponentId) {
        if (opponentId.equals(userId)) throw new ApiException("OPONENTE_INVALIDO", "Você não pode atacar a si mesmo");
        ArenaProfile mine = profiles.findById(userId).orElseThrow(() -> new ApiException("ARENA_NAO_ENCONTRADA", "Perfil de arena não encontrado", HttpStatus.NOT_FOUND));
        ArenaProfile theirs = profiles.findById(opponentId).orElseThrow(() -> new ApiException("OPONENTE_NAO_ENCONTRADO", "Oponente não encontrado", HttpStatus.NOT_FOUND));
        List<PlayerCharacter> myTeam = playerCharacters.findByUserIdAndTeamSlotIsNotNullOrderByTeamSlotAsc(userId);
        if (myTeam.isEmpty()) throw new ApiException("TIME_VAZIO", "Monte seu time antes de lutar");
        List<PlayerCharacter> defTeam = parseDefenseTeam(theirs).stream()
                .map(id -> playerCharacters.findById(id).orElse(null)).filter(Objects::nonNull).toList();
        if (defTeam.isEmpty()) throw new ApiException("DEFESA_VAZIA", "Oponente sem time de defesa");

        List<Fighter> teamA = myTeam.stream().map(pc -> toFighter(pc, "A", "P:")).toList();
        List<Fighter> teamB = defTeam.stream().map(pc -> toFighter(pc, "B", "D:")).toList();
        Map<Long, JutsuSpec> catalog = battleService.jutsuCatalog();
        Map<String, List<JutsuSpec>> jutsusByFighter = new HashMap<>();
        myTeam.forEach(pc -> jutsusByFighter.put("P:" + pc.getId(), jutsusOf(pc)));
        defTeam.forEach(pc -> jutsusByFighter.put("D:" + pc.getId(), jutsusOf(pc)));

        long seed = new SecureRandom().nextLong();
        BattleState state = engine.startBattle(new ArrayList<>(teamA), new ArrayList<>(teamB), seed);
        int guard = 0;
        while (!state.finished && guard++ < 500) {
            Fighter current = state.currentFighter();
            if (current == null) break;
            List<JutsuSpec> options = jutsusByFighter.getOrDefault(current.id, List.of()).stream()
                    .filter(j -> j.chakraCost() <= current.chakra && current.cooldowns.getOrDefault(j.id(), 0) == 0)
                    .toList();
            if (options.isEmpty()) { engine.passTurn(state); continue; }
            JutsuSpec chosen = options.stream()
                    .filter(j -> j.type() == JutsuType.HEAL && current.hp < current.maxHp * 0.4)
                    .findFirst()
                    .orElse(options.stream().filter(j -> j.type() == JutsuType.ATTACK)
                            .max(Comparator.comparingInt(JutsuSpec::power))
                            .orElse(options.get(0)));
            List<Fighter> enemies = state.fighters.stream().filter(f -> !f.team.equals(current.team) && f.isAlive()).toList();
            List<Fighter> allies = state.fighters.stream().filter(f -> f.team.equals(current.team) && f.isAlive()).toList();
            String targetId;
            if (chosen.targetType() == TargetType.SELF) targetId = current.id;
            else if (chosen.type() == JutsuType.HEAL || chosen.type() == JutsuType.BUFF) {
                targetId = allies.stream().min(Comparator.comparingDouble(f -> (double) f.hp / f.maxHp)).map(f -> f.id).orElse(current.id);
            } else {
                targetId = enemies.isEmpty() ? null : enemies.get(state.rng.nextInt(enemies.size())).id;
            }
            try {
                engine.applyAction(state, new BattleEngine.Action(current.id, chosen.id(), targetId, state.expectedSeq), catalog);
            } catch (Exception e) { engine.passTurn(state); }
        }
        Battle battle = battles.save(Battle.builder().id(UUID.randomUUID()).type(BattleType.PVP)
                .attackerId(userId).defenderId(opponentId).rngSeed(seed).result(state.result)
                .state(BattleStateCodec.toJson(state)).log(BattleStateCodec.logToJson(state)).build());
        boolean attackerWon = "A".equals(state.winnerTeam);
        mine.setWins(mine.getWins() + (attackerWon ? 1 : 0));
        mine.setLosses(mine.getLosses() + (attackerWon ? 0 : 1));
        mine.setRating(Math.max(0, mine.getRating() + (attackerWon ? 25 : -20)));
        theirs.setWins(theirs.getWins() + (attackerWon ? 0 : 1));
        theirs.setLosses(theirs.getLosses() + (attackerWon ? 1 : 0));
        theirs.setRating(Math.max(0, theirs.getRating() + (attackerWon ? -20 : 25)));
        profiles.save(mine); profiles.save(theirs);
        notifications.notifyUser(opponentId, "ARENA_ATTACKED", Map.of(
                "battleId", battle.getId().toString(), "attackerId", userId,
                "attackerWon", attackerWon, "ratingChange", attackerWon ? -20 : 25));
        return BattleService.toDto(battle.getId().toString(), state);
    }
}
