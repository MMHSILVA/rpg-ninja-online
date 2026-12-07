package com.ninjarpg.domain.combat;

import com.ninjarpg.domain.enums.JutsuType;
import com.ninjarpg.domain.enums.TargetType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Motor de combate em Java puro, sem Spring e sem banco.
 * O servidor é a única fonte de verdade: o cliente só envia a ação escolhida.
 *
 * Regras (PDF + decisões do Marcelo):
 * - Ação individual por turno, na ordem de velocidade (TurnQueue).
 * - Ação inválida é rejeitada sem gastar chakra/cooldown (validação antes do consumo).
 * - Combos: se um aliado acertar o MESMO alvo que o aliado anterior acertou,
 *   o combo sobe (+1) e o dano ganha +10% por nível de combo (máx. +50%).
 *   Cura/buff não quebra o combo; errar o alvo (outro alvo) ou um turno inimigo zera o combo.
 * - Vitória: time adversário sem lutadores vivos. Limite de 30 rodadas:
 *   vence o time com maior % de HP total restante; empate vira DRAW.
 */
public class BattleEngine {

    public record Action(String actorId, long jutsuId, String targetId, int actionSeq) {}

    private final List<PassiveEffect> passives;

    public BattleEngine() { this(List.of()); }
    public BattleEngine(List<PassiveEffect> passives) { this.passives = passives; }

    public BattleState startBattle(List<Fighter> teamA, List<Fighter> teamB, long rngSeed) {
        BattleState state = new BattleState(rngSeed);
        state.fighters.addAll(teamA);
        state.fighters.addAll(teamB);
        state.turnOrder = TurnQueue.buildOrder(state.fighters, state);
        state.addEvent("BATTLE_START", null, null, null, 0,
                "Batalha iniciada, seed " + rngSeed + ", ordem: " + String.join(",", state.turnOrder));
        for (PassiveEffect p : passives) {
            if (p.trigger() == PassiveEffect.Trigger.BATTLE_START) {
                for (Fighter f : state.fighters) p.apply(state, f);
            }
        }
        return state;
    }

    /** Aplica uma ação. `jutsus` é o catálogo (id -> spec) carregado do banco pelo BattleService. */
    public BattleState applyAction(BattleState state, Action action, Map<Long, JutsuSpec> jutsus) {
        if (state.finished) throw new BattleException("BATALHA_ENCERRADA", "A batalha já terminou");
        if (action.actionSeq() != state.expectedSeq)
            throw new BattleException("ACAO_FORA_DE_ORDEM", "Esperado action_seq " + state.expectedSeq);
        Fighter actor = state.fighter(action.actorId());
        if (actor == null) throw new BattleException("ATOR_INVALIDO", "Ator desconhecido");
        Fighter current = state.currentFighter();
        if (current == null || !current.id.equals(actor.id))
            throw new BattleException("NAO_E_SUA_VEZ", "Não é a vez de " + actor.name);
        if (!actor.isAlive()) throw new BattleException("ATOR_DERROTADO", actor.name + " está derrotado");
        JutsuSpec jutsu = jutsus.get(action.jutsuId());
        if (jutsu == null) throw new BattleException("JUTSU_INVALIDO", "Jutsu desconhecido");
        int cd = actor.cooldowns.getOrDefault(jutsu.id(), 0);
        if (cd > 0) throw new BattleException("COOLDOWN_ATIVO", jutsu.name() + " em cooldown por " + cd + " turnos");
        if (actor.chakra < jutsu.chakraCost())
            throw new BattleException("CHAKRA_INSUFICIENTE", "Chakra insuficiente para " + jutsu.name());

        List<Fighter> targets = resolveTargets(state, actor, jutsu, action.targetId());
        if (targets.isEmpty()) throw new BattleException("ALVO_INVALIDO", "Nenhum alvo válido");

        // Validação passou: só agora consome recursos.
        actor.chakra -= jutsu.chakraCost();
        if (jutsu.cooldown() > 0) actor.cooldowns.put(jutsu.id(), jutsu.cooldown());

        boolean hitSameTarget = false;
        for (Fighter target : targets) {
            switch (jutsu.type()) {
                case ATTACK -> {
                    double comboMult = comboMultiplier(state, actor, target);
                    int dmg = DamageCalculator.calculate(jutsu.power(), actor.effectiveAttack(),
                            target.defense, jutsu.element(), target.element, state.rng, comboMult);
                    int dealt = target.takeDamage(dmg);
                    state.addEvent("DAMAGE", actor.id, target.id, jutsu.name(), dealt,
                            actor.name + " usou " + jutsu.name() + " em " + target.name + ": " + dealt + " de dano"
                                    + (comboMult > 1.0 ? " (combo x" + String.format("%.1f", comboMult) + ")" : ""));
                    if (!target.isAlive()) state.addEvent("FAINT", target.id, target.id, null, 0, target.name + " caiu");
                    hitSameTarget = true;
                    updateCombo(state, actor, target);
                }
                case HEAL -> {
                    int amount = DamageCalculator.healAmount(jutsu.power(), actor.effectiveAttack());
                    target.heal(amount);
                    state.addEvent("HEAL", actor.id, target.id, jutsu.name(), amount, target.name + " recuperou " + amount + " de HP");
                }
                case BUFF -> {
                    StatusProcessor.applyStatus(target, jutsu.statusType(), jutsu.statusMagnitude(), jutsu.statusDuration(), state);
                    state.addEvent("BUFF", actor.id, target.id, jutsu.name(), jutsu.statusMagnitude(), jutsu.name() + " em " + target.name);
                }
                case DEBUFF -> {
                    StatusProcessor.applyStatus(target, jutsu.statusType(), jutsu.statusMagnitude(), jutsu.statusDuration(), state);
                    state.addEvent("DEBUFF", actor.id, target.id, jutsu.name(), jutsu.statusMagnitude(), jutsu.name() + " em " + target.name);
                }
            }
        }
        if (jutsu.type() == JutsuType.ATTACK && !hitSameTarget) state.comboCount = 0;
        state.expectedSeq++;
        checkVictory(state);
        if (!state.finished) advanceTurn(state);
        return state;
    }

    /** Passa a vez sem agir (usado pela IA da arena quando o lutador não tem chakra para nenhum jutsu). */
    public void passTurn(BattleState state) {
        if (state.finished) return;
        Fighter current = state.currentFighter();
        state.addEvent("PASS", current == null ? null : current.id, null, null, 0,
                (current == null ? "Lutador" : current.name) + " passou a vez (sem chakra)");
        state.expectedSeq++;
        state.comboCount = 0;
        advanceTurn(state);
    }

    private double comboMultiplier(BattleState state, Fighter actor, Fighter target) {
        // Combo só conta se o aliado anterior acertou o mesmo alvo e o turno atual é do mesmo time.
        if (state.comboCount > 0 && state.lastAttackerTeam != null && state.lastAttackerTeam.equals(actor.team)
                && target.id.equals(state.lastTargetId)) {
            return Math.min(1.5, 1.0 + 0.1 * state.comboCount);
        }
        return 1.0;
    }

    private void updateCombo(BattleState state, Fighter actor, Fighter target) {
        if (state.lastAttackerTeam != null && state.lastAttackerTeam.equals(actor.team)
                && target.id.equals(state.lastTargetId)) {
            state.comboCount++;
        } else {
            state.comboCount = 1;
        }
        state.lastAttackerTeam = actor.team;
        state.lastTargetId = target.id;
    }

    private List<Fighter> resolveTargets(BattleState state, Fighter actor, JutsuSpec jutsu, String targetId) {
        List<Fighter> out = new ArrayList<>();
        switch (jutsu.targetType()) {
            case SINGLE -> {
                Fighter t = targetId == null ? null : state.fighter(targetId);
                if (t == null || !t.isAlive()) return out;
                boolean enemy = !t.team.equals(actor.team);
                if ((jutsu.type() == JutsuType.ATTACK || jutsu.type() == JutsuType.DEBUFF) && !enemy) return out;
                if ((jutsu.type() == JutsuType.HEAL || jutsu.type() == JutsuType.BUFF) && enemy) return out;
                out.add(t);
            }
            case ALL_ENEMIES -> state.fighters.stream()
                    .filter(f -> !f.team.equals(actor.team) && f.isAlive()).forEach(out::add);
            case ALLY -> {
                Fighter t = targetId == null ? null : state.fighter(targetId);
                if (t != null && t.team.equals(actor.team) && t.isAlive()) out.add(t);
            }
            case SELF -> out.add(actor);
        }
        return out;
    }

    /** Avança para o próximo lutador vivo, processando status de início de turno e pulando atordoados. */
    private void advanceTurn(BattleState state) {
        for (int guard = 0; guard < state.turnOrder.size() * 2 + 4; guard++) {
            state.turnIndex++;
            if (state.turnIndex >= state.turnOrder.size()) {
                state.turnIndex = 0;
                state.round++;
                // Cooldowns descem 1 por rodada
                for (Fighter f : state.fighters) {
                    f.cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
                    f.cooldowns.values().removeIf(v -> v == 0);
                }
                if (state.round > BattleState.MAX_ROUNDS) { finishByTimeout(state); return; }
                state.turnOrder = TurnQueue.buildOrder(state.fighters, state);
            }
            Fighter next = state.currentFighter();
            if (next == null || !next.isAlive()) continue;
            for (PassiveEffect p : passives) {
                if (p.trigger() == PassiveEffect.Trigger.TURN_START) p.apply(state, next);
            }
            boolean stunned = StatusProcessor.processTurnStart(next, state);
            checkVictory(state);
            if (state.finished) return;
            if (stunned) continue; // pula o turno do atordoado
            return;
        }
        checkVictory(state);
    }

    private void checkVictory(BattleState state) {
        boolean aAlive = state.teamAlive("A");
        boolean bAlive = state.teamAlive("B");
        if (!aAlive && !bAlive) { finish(state, "DRAW", "DRAW"); }
        else if (!bAlive) { finish(state, "A", "A"); }
        else if (!aAlive) { finish(state, "B", "B"); }
    }

    private void finishByTimeout(BattleState state) {
        double hpA = hpPct(state, "A"), hpB = hpPct(state, "B");
        if (Math.abs(hpA - hpB) < 0.001) finish(state, "DRAW", "DRAW");
        else finish(state, hpA > hpB ? "A" : "B", hpA > hpB ? "A" : "B");
    }

    private double hpPct(BattleState state, String team) {
        int cur = 0, max = 0;
        for (Fighter f : state.fighters) if (f.team.equals(team)) { cur += f.hp; max += f.maxHp; }
        return max == 0 ? 0 : (double) cur / max;
    }

    private void finish(BattleState state, String winner, String result) {
        state.finished = true;
        state.winnerTeam = winner;
        state.result = result;
        state.addEvent("BATTLE_END", null, null, null, 0, "Fim de batalha: vencedor " + winner);
    }
}
