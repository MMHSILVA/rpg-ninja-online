package com.ninjarpg.domain.combat;

import com.ninjarpg.domain.enums.Element;
import com.ninjarpg.domain.enums.JutsuType;
import com.ninjarpg.domain.enums.TargetType;
import com.ninjarpg.service.BattleStateCodec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Afinidade de elementos, codec de estado e progressão. */
class CombatSupportTest {

    @Test
    void afinidade_cicloCompleto() {
        assertEquals(1.5, Element.affinity(Element.FOGO, Element.VENTO));
        assertEquals(0.75, Element.affinity(Element.FOGO, Element.AGUA));
        assertEquals(1.5, Element.affinity(Element.AGUA, Element.FOGO));
        assertEquals(0.75, Element.affinity(Element.AGUA, Element.RAIO));
        assertEquals(1.5, Element.affinity(Element.RAIO, Element.AGUA));
        assertEquals(0.75, Element.affinity(Element.RAIO, Element.TERRA));
        assertEquals(1.5, Element.affinity(Element.TERRA, Element.RAIO));
        assertEquals(0.75, Element.affinity(Element.TERRA, Element.VENTO));
        assertEquals(1.5, Element.affinity(Element.VENTO, Element.TERRA));
        assertEquals(0.75, Element.affinity(Element.VENTO, Element.FOGO));
        assertEquals(1.0, Element.affinity(Element.SOMBRA, Element.FOGO));
        assertEquals(1.0, Element.affinity(Element.FOGO, Element.FOGO));
    }

    @Test
    void dano_variacaoDentroDoIntervalo() {
        for (int i = 0; i < 50; i++) {
            int dmg = DamageCalculator.calculate(50, 60, 40, Element.FOGO, Element.FOGO, new java.util.Random(i), 1.0);
            // base 75 * variância 0.9..1.1 -> 68..83 (arredondado)
            assertTrue(dmg >= 67 && dmg <= 84, "dano fora do intervalo: " + dmg);
        }
    }

    @Test
    void codec_roundTrip_preservaEstado() {
        var engine = new BattleEngine();
        var a = new Fighter("A1", "A1", "A", Element.FOGO, 500, 100, 60, 40, 90);
        var b = new Fighter("B1", "B1", "B", Element.AGUA, 500, 100, 50, 40, 10);
        var state = engine.startBattle(List.of(a), List.of(b), 77L);
        var spec = new JutsuSpec(1L, "Golpe", JutsuType.ATTACK, Element.FOGO, 50, 10, 0, TargetType.SINGLE);
        engine.applyAction(state, new BattleEngine.Action("A1", 1L, "B1", 1), java.util.Map.of(1L, spec));
        String json = BattleStateCodec.toJson(state);
        BattleState restored = BattleStateCodec.fromJson(json);
        assertEquals(state.fighter("B1").hp, restored.fighter("B1").hp);
        assertEquals(state.fighter("A1").chakra, restored.fighter("A1").chakra);
        assertEquals(state.expectedSeq, restored.expectedSeq);
        assertEquals(state.round, restored.round);
        assertEquals(state.log.size(), restored.log.size());
        assertEquals(state.turnOrder, restored.turnOrder);
    }

    @Test
    void progressao_xpECusto() {
        var progression = new com.ninjarpg.service.ProgressionService(null, null, null, null);
        assertEquals(100, progression.xpToNext(1));
        assertEquals(300, progression.xpToNext(3));
        assertEquals(50, progression.levelUpCost(1));
        assertEquals(150, progression.levelUpCost(3));
        assertEquals(4, com.ninjarpg.service.ProgressionService.TEAM_SIZE);
    }
}
