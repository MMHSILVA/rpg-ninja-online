package com.ninjarpg.domain.combat;

import com.ninjarpg.domain.enums.StatusType;
import java.util.ArrayList;
import java.util.List;

/** Processa status no início do turno do alvo. Java puro. */
public final class StatusProcessor {
    private StatusProcessor() {}

    /** Aplica BURN (dano) no início do turno. Retorna true se o lutador ficou atordoado (pula o turno). */
    public static boolean processTurnStart(Fighter f, BattleState state) {
        var burn = f.statuses.get(StatusType.BURN);
        if (burn != null && f.isAlive()) {
            int dmg = f.takeDamage(burn.magnitude());
            state.addEvent("STATUS_BURN", f.id, f.id, null, dmg, "Queimadura causou " + dmg + " de dano");
            if (!f.isAlive()) {
                state.addEvent("FAINT", f.id, f.id, null, 0, f.name + " caiu pela queimadura");
            }
        }
        boolean stunned = f.statuses.containsKey(StatusType.STUN);
        if (stunned) {
            state.addEvent("STATUS_STUN", f.id, f.id, null, 0, f.name + " está atordoado e perde o turno");
        }
        // Decrementa durações (exceto escudo, que é absorvido por dano)
        List<StatusType> expired = new ArrayList<>();
        for (var e : f.statuses.entrySet()) {
            if (e.getKey() == StatusType.SHIELD) continue;
            int left = e.getValue().remainingTurns() - 1;
            if (left <= 0) expired.add(e.getKey());
            else f.statuses.put(e.getKey(), new Fighter.StatusInstance(e.getKey(), e.getValue().magnitude(), left));
        }
        expired.forEach(f.statuses::remove);
        return stunned;
    }

    public static void applyStatus(Fighter target, StatusType type, int magnitude, int duration, BattleState state) {
        if (type == null || type == StatusType.NONE) return;
        if (type == StatusType.SHIELD) {
            target.shield += magnitude;
            state.addEvent("STATUS_SHIELD", target.id, target.id, null, magnitude, "Escudo de " + magnitude);
            return;
        }
        target.statuses.put(type, new Fighter.StatusInstance(type, magnitude, Math.max(1, duration)));
        state.addEvent("STATUS_APPLY", target.id, target.id, null, magnitude, type + " aplicado por " + duration + " turnos");
    }
}
