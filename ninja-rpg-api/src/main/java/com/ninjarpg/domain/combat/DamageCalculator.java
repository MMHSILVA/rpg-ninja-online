package com.ninjarpg.domain.combat;

import com.ninjarpg.domain.enums.Element;
import java.util.Random;

/** Dano = power × attack ÷ defense, ajustado por afinidade e variação do seed. Java puro. */
public final class DamageCalculator {
    private DamageCalculator() {}

    public static int calculate(int power, int attack, int defense, Element atkElement,
                                Element defElement, Random rng, double comboMultiplier) {
        double base = (double) power * Math.max(1, attack) / Math.max(1, defense);
        double variance = 0.9 + rng.nextDouble() * 0.2; // 0.90–1.10, determinístico pelo seed
        double affinity = Element.affinity(atkElement, defElement);
        return Math.max(1, (int) Math.round(base * variance * affinity * comboMultiplier));
    }

    public static int healAmount(int power, int attack) {
        return Math.max(1, power + attack / 4);
    }
}
