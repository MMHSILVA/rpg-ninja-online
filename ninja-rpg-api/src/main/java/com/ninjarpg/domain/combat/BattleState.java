package com.ninjarpg.domain.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Estado mutável de uma batalha. Criado pelo BattleEngine a partir do seed. */
public class BattleState {
    public static final int MAX_ROUNDS = 30;

    public final long rngSeed;
    public final Random rng;
    public final List<Fighter> fighters = new ArrayList<>();
    public final List<BattleEvent> log = new ArrayList<>();
    public List<String> turnOrder = new ArrayList<>();
    public int turnIndex = 0;
    public int round = 1;
    public int expectedSeq = 1;
    public int comboCount = 0;
    public String lastTargetId = null;
    public String lastAttackerTeam = null;
    public boolean finished = false;
    public String winnerTeam = null; // "A", "B" ou "DRAW"
    public String result = null;

    public BattleState(long rngSeed) {
        this.rngSeed = rngSeed;
        this.rng = new Random(rngSeed);
    }

    public Fighter fighter(String id) {
        return fighters.stream().filter(f -> f.id.equals(id)).findFirst().orElse(null);
    }

    public Fighter currentFighter() {
        if (turnOrder.isEmpty() || finished) return null;
        return fighter(turnOrder.get(turnIndex % turnOrder.size()));
    }

    public boolean teamAlive(String team) {
        return fighters.stream().anyMatch(f -> f.team.equals(team) && f.isAlive());
    }

    public void addEvent(String type, String actorId, String targetId, String jutsuName, int value, String detail) {
        log.add(new BattleEvent(round, expectedSeq, type, actorId, targetId, jutsuName, value, detail));
    }
}
