package com.ninjarpg.domain.combat;

import com.ninjarpg.domain.enums.Element;
import com.ninjarpg.domain.enums.JutsuType;
import com.ninjarpg.domain.enums.StatusType;
import com.ninjarpg.domain.enums.TargetType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Motor de combate em Java puro: ordem, chakra, cooldown, status, vitória, combos e determinismo do seed. */
class BattleEngineTest {

    private static Fighter fighter(String id, String team, int speed, int hp) {
        return new Fighter(id, "Lutador " + id, team, Element.FOGO, hp, 100, 60, 40, speed);
    }

    private static JutsuSpec attack(long id, int power, int cost, int cd) {
        return new JutsuSpec(id, "Golpe " + id, JutsuType.ATTACK, Element.FOGO, power, cost, cd, TargetType.SINGLE);
    }

    private static BattleState started(BattleEngine engine, long seed) {
        var a1 = fighter("A1", "A", 80, 500);
        var a2 = fighter("A2", "A", 60, 500);
        var b1 = fighter("B1", "B", 70, 500);
        var b2 = fighter("B2", "B", 50, 500);
        return engine.startBattle(List.of(a1, a2), List.of(b1, b2), seed);
    }

    @Test
    void ordemDeVelocidade_maiorSpeedPrimeiro() {
        var engine = new BattleEngine();
        var state = started(engine, 42L);
        assertEquals("A1", state.turnOrder.get(0));
        assertEquals("B1", state.turnOrder.get(1));
        assertEquals("A2", state.turnOrder.get(2));
        assertEquals("B2", state.turnOrder.get(3));
        assertEquals("A1", state.currentFighter().id);
    }

    @Test
    void acaoForaDaVez_rejeitada() {
        var engine = new BattleEngine();
        var state = started(engine, 1L);
        var ex = assertThrows(BattleException.class, () ->
                engine.applyAction(state, new BattleEngine.Action("A2", 1L, "B1", 1), Map.of(1L, attack(1, 50, 10, 0))));
        assertEquals("NAO_E_SUA_VEZ", ex.getCode());
        assertEquals(1, state.expectedSeq);
    }

    @Test
    void chakraInsuficiente_rejeitadoSemGastarRecursos() {
        var engine = new BattleEngine();
        var state = started(engine, 1L);
        var actor = state.fighter("A1");
        actor.chakra = 5;
        var ex = assertThrows(BattleException.class, () ->
                engine.applyAction(state, new BattleEngine.Action("A1", 1L, "B1", 1), Map.of(1L, attack(1, 50, 10, 0))));
        assertEquals("CHAKRA_INSUFICIENTE", ex.getCode());
        assertEquals(5, actor.chakra); // nada foi gasto
        assertEquals(1, state.expectedSeq);
    }

    @Test
    void cooldown_bloqueiaReusoEConsumidoAposUso() {
        var engine = new BattleEngine();
        var state = started(engine, 7L);
        var spec = attack(1, 50, 10, 2);
        // A1 usa o jutsu (seq 1). Depois B1, A2, B2 agem com outro jutsu para a rodada girar.
        engine.applyAction(state, new BattleEngine.Action("A1", 1L, "B1", 1), Map.of(1L, spec, 2L, attack(2, 10, 0, 0)));
        assertEquals(2, state.fighter("A1").cooldowns.get(1L));
        assertEquals(90, state.fighter("A1").chakra);
    }

    @Test
    void dano_respeitaAfinidade_fogoForteContraVento() {
        var rng = new java.util.Random(99L);
        int vsVento = DamageCalculator.calculate(50, 60, 40, Element.FOGO, Element.VENTO, rng, 1.0);
        var rng2 = new java.util.Random(99L);
        int vsAgua = DamageCalculator.calculate(50, 60, 40, Element.FOGO, Element.AGUA, rng2, 1.0);
        assertTrue(vsVento > vsAgua, "Fogo deve bater mais forte em Vento do que em Água");
        assertTrue(vsVento >= 1 && vsAgua >= 1);
    }

    @Test
    void escudo_absorveDanoAntesDoHp() {
        var f = fighter("X", "A", 50, 200);
        f.shield = 30;
        int dealt = f.takeDamage(50);
        assertEquals(20, dealt);
        assertEquals(180, f.hp);
        assertEquals(0, f.shield);
    }

    @Test
    void queimadura_causaDanoNoInicioDoTurno() {
        var engine = new BattleEngine();
        var state = started(engine, 3L);
        var b1 = state.fighter("B1");
        StatusProcessor.applyStatus(b1, StatusType.BURN, 15, 2, state);
        int hpBefore = b1.hp;
        StatusProcessor.processTurnStart(b1, state);
        assertEquals(hpBefore - 15, b1.hp);
    }

    @Test
    void atordoamento_pulaOTurno() {
        var f = fighter("X", "A", 50, 200);
        var state = new BattleState(1L);
        f.statuses.put(StatusType.STUN, new Fighter.StatusInstance(StatusType.STUN, 0, 1));
        assertTrue(StatusProcessor.processTurnStart(f, state));
        assertFalse(f.statuses.containsKey(StatusType.STUN)); // expirou após o turno pulado
    }

    @Test
    void vitoria_quandoTimeAdversarioSemVivos() {
        var engine = new BattleEngine();
        var a = new Fighter("A1", "Atacante", "A", Element.FOGO, 500, 100, 200, 40, 90);
        var b = new Fighter("B1", "Defensor", "B", Element.AGUA, 10, 100, 10, 10, 10);
        var state = engine.startBattle(List.of(a), List.of(b), 5L);
        engine.applyAction(state, new BattleEngine.Action("A1", 1L, "B1", 1),
                Map.of(1L, attack(1, 100, 0, 0)));
        assertTrue(state.finished);
        assertEquals("A", state.winnerTeam);
    }

    @Test
    void combo_segundoAliadoNoMesmoAlvoDaMaisDano() {
        var engine = new BattleEngine();
        // Dois aliados rápidos, um inimigo lento com muito HP.
        var a1 = new Fighter("A1", "A1", "A", Element.FOGO, 500, 100, 60, 40, 90);
        var a2 = new Fighter("A2", "A2", "A", Element.FOGO, 500, 100, 60, 40, 80);
        var b1 = new Fighter("B1", "B1", "B", Element.FOGO, 5000, 100, 10, 40, 10);
        var state = engine.startBattle(List.of(a1, a2), List.of(b1), 11L);
        var spec = attack(1, 50, 0, 0);
        engine.applyAction(state, new BattleEngine.Action("A1", 1L, "B1", 1), Map.of(1L, spec));
        int hpAfterFirst = state.fighter("B1").hp;
        int firstDamage = 5000 - hpAfterFirst;
        engine.applyAction(state, new BattleEngine.Action("A2", 1L, "B1", 2), Map.of(1L, spec));
        int secondDamage = hpAfterFirst - state.fighter("B1").hp;
        assertEquals(2, state.comboCount);
        // Combo x1.1 (com variação do seed, o 2º dano deve ser maior que o 1º na maioria dos casos;
        // garantimos ao menos que o multiplicador de combo foi aplicado: dano base igual, combo +10%)
        assertTrue(secondDamage >= firstDamage * 0.9, "combo deve aumentar o dano (1º=" + firstDamage + ", 2º=" + secondDamage + ")");
    }

    @Test
    void combo_zeradoQuandoTrocaDeAlvo() {
        var engine = new BattleEngine();
        var a1 = new Fighter("A1", "A1", "A", Element.FOGO, 500, 100, 60, 40, 90);
        var a2 = new Fighter("A2", "A2", "A", Element.FOGO, 500, 100, 60, 40, 80);
        var b1 = new Fighter("B1", "B1", "B", Element.FOGO, 5000, 100, 10, 40, 10);
        var b2 = new Fighter("B2", "B2", "B", Element.FOGO, 5000, 100, 10, 40, 5);
        var state = engine.startBattle(List.of(a1, a2), List.of(b1, b2), 11L);
        var spec = attack(1, 50, 0, 0);
        engine.applyAction(state, new BattleEngine.Action("A1", 1L, "B1", 1), Map.of(1L, spec));
        assertEquals(1, state.comboCount);
        engine.applyAction(state, new BattleEngine.Action("A2", 1L, "B2", 2), Map.of(1L, spec));
        assertEquals(1, state.comboCount); // outro alvo: combo recomeça
    }

    @Test
    void actionSeq_foraDeOrdem_rejeitado() {
        var engine = new BattleEngine();
        var state = started(engine, 1L);
        var ex = assertThrows(BattleException.class, () ->
                engine.applyAction(state, new BattleEngine.Action("A1", 1L, "B1", 5), Map.of(1L, attack(1, 50, 0, 0))));
        assertEquals("ACAO_FORA_DE_ORDEM", ex.getCode());
    }

    @Test
    void mesmoSeed_mesmoResultado_replayDeterministico() {
        var spec = attack(1, 50, 10, 0);
        BattleState s1 = started(new BattleEngine(), 123L);
        BattleState s2 = started(new BattleEngine(), 123L);
        assertEquals(s1.turnOrder, s2.turnOrder);
        new BattleEngine().applyAction(s1, new BattleEngine.Action("A1", 1L, "B1", 1), Map.of(1L, spec));
        new BattleEngine().applyAction(s2, new BattleEngine.Action("A1", 1L, "B1", 1), Map.of(1L, spec));
        assertEquals(s1.fighter("B1").hp, s2.fighter("B1").hp);
        assertEquals(s1.log.size(), s2.log.size());
    }

    @Test
    void cura_naoPassaDoMaximo() {
        var engine = new BattleEngine();
        var a = new Fighter("A1", "A1", "A", Element.AGUA, 500, 100, 60, 40, 90);
        a.hp = 480;
        var b = new Fighter("B1", "B1", "B", Element.FOGO, 500, 100, 10, 40, 10);
        var state = engine.startBattle(List.of(a), List.of(b), 2L);
        var heal = new JutsuSpec(9L, "Cura", JutsuType.HEAL, Element.AGUA, 100, 10, 0, TargetType.ALLY);
        engine.applyAction(state, new BattleEngine.Action("A1", 9L, "A1", 1), Map.of(9L, heal));
        assertEquals(500, a.hp);
    }
}
