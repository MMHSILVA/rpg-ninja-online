package com.ninjarpg.domain.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Fila de turnos: maior velocidade primeiro; empates decididos pelo seed da batalha. */
public final class TurnQueue {
    private TurnQueue() {}

    public static List<String> buildOrder(List<Fighter> fighters, BattleState state) {
        List<Fighter> alive = new ArrayList<>(fighters.stream().filter(Fighter::isAlive).toList());
        // Embaralha com o seed antes de ordenar: empates de velocidade ficam determinísticos pelo seed.
        for (int i = alive.size() - 1; i > 0; i--) {
            int j = state.rng.nextInt(i + 1);
            Fighter tmp = alive.get(i); alive.set(i, alive.get(j)); alive.set(j, tmp);
        }
        alive.sort(Comparator.comparingInt(Fighter::effectiveSpeed).reversed());
        return alive.stream().map(f -> f.id).toList();
    }
}
