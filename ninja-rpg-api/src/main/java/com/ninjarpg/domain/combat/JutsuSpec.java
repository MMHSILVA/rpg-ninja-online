package com.ninjarpg.domain.combat;

import com.ninjarpg.domain.enums.Element;
import com.ninjarpg.domain.enums.JutsuType;
import com.ninjarpg.domain.enums.StatusType;
import com.ninjarpg.domain.enums.TargetType;

/** Definição de um jutsu para o motor. Java puro: vem do banco (BattleService), nunca é calculada no cliente. */
public record JutsuSpec(
        long id, String name, JutsuType type, Element element, int power,
        int chakraCost, int cooldown, TargetType targetType,
        StatusType statusType, int statusMagnitude, int statusDuration) {
    public JutsuSpec(long id, String name, JutsuType type, Element element, int power,
                     int chakraCost, int cooldown, TargetType targetType) {
        this(id, name, type, element, power, chakraCost, cooldown, targetType, StatusType.NONE, 0, 0);
    }
}
