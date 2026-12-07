package com.ninjarpg.domain.combat;

import com.ninjarpg.domain.enums.Element;
import com.ninjarpg.domain.enums.StatusType;
import java.util.HashMap;
import java.util.Map;

/** Um combatente dentro de uma batalha (snapshot congelado no início). */
public class Fighter {
    public final String id;
    public final String name;
    public final String team; // "A" atacante, "B" defensor
    public final Element element;
    public final int maxHp;
    public final int maxChakra;
    public final int attack;
    public final int defense;
    public final int speed;
    public int hp;
    public int chakra;
    public int shield;
    public final Map<StatusType, StatusInstance> statuses = new HashMap<>();
    public final Map<Long, Integer> cooldowns = new HashMap<>();

    public Fighter(String id, String name, String team, Element element,
                   int maxHp, int maxChakra, int attack, int defense, int speed) {
        this.id = id; this.name = name; this.team = team; this.element = element;
        this.maxHp = maxHp; this.maxChakra = maxChakra;
        this.attack = attack; this.defense = defense; this.speed = speed;
        this.hp = maxHp; this.chakra = maxChakra;
    }

    public boolean isAlive() { return hp > 0; }

    public int effectiveAttack() {
        int atk = attack;
        if (statuses.containsKey(StatusType.ATK_UP)) atk += statuses.get(StatusType.ATK_UP).magnitude();
        if (statuses.containsKey(StatusType.ATK_DOWN)) atk -= statuses.get(StatusType.ATK_DOWN).magnitude();
        return Math.max(1, atk);
    }

    public int effectiveSpeed() {
        int spd = speed;
        if (statuses.containsKey(StatusType.SPD_DOWN)) spd -= statuses.get(StatusType.SPD_DOWN).magnitude();
        return Math.max(1, spd);
    }

    /** Dano aplicado respeitando escudo; retorna o dano que passou para o HP. */
    public int takeDamage(int raw) {
        int absorbed = Math.min(shield, raw);
        shield -= absorbed;
        int toHp = raw - absorbed;
        hp = Math.max(0, hp - toHp);
        return toHp;
    }

    public void heal(int amount) { hp = Math.min(maxHp, hp + amount); }

    public record StatusInstance(StatusType type, int magnitude, int remainingTurns) {}
}
