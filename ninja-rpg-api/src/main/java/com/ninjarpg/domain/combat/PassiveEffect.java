package com.ninjarpg.domain.combat;

/** Gancho de passivas: o motor chama a interface em cada gatilho sem conhecer passivas específicas. */
public interface PassiveEffect {
    enum Trigger { BATTLE_START, TURN_START, ON_HIT, ON_DEATH }
    Trigger trigger();
    void apply(BattleState state, Fighter owner);
}
