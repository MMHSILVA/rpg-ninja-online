package com.ninjarpg.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ninjarpg.domain.combat.BattleEvent;
import com.ninjarpg.domain.combat.BattleState;
import com.ninjarpg.domain.combat.Fighter;
import com.ninjarpg.domain.enums.Element;
import com.ninjarpg.domain.enums.StatusType;

import java.util.ArrayList;

/** Serializa/desserializa BattleState para JSON (colunas battles.state e battles.log). */
public final class BattleStateCodec {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private BattleStateCodec() {}

    public static String toJson(BattleState s) {
        try {
            ObjectNode root = MAPPER.createObjectNode();
            root.put("rngSeed", s.rngSeed);
            root.put("round", s.round);
            root.put("turnIndex", s.turnIndex);
            root.put("expectedSeq", s.expectedSeq);
            root.put("comboCount", s.comboCount);
            root.put("lastTargetId", s.lastTargetId);
            root.put("lastAttackerTeam", s.lastAttackerTeam);
            root.put("finished", s.finished);
            root.put("winnerTeam", s.winnerTeam);
            root.put("result", s.result);
            ArrayNode order = root.putArray("turnOrder");
            s.turnOrder.forEach(order::add);
            ArrayNode fighters = root.putArray("fighters");
            for (Fighter f : s.fighters) {
                ObjectNode n = fighters.addObject();
                n.put("id", f.id); n.put("name", f.name); n.put("team", f.team);
                n.put("element", f.element.name());
                n.put("maxHp", f.maxHp); n.put("maxChakra", f.maxChakra);
                n.put("attack", f.attack); n.put("defense", f.defense); n.put("speed", f.speed);
                n.put("hp", f.hp); n.put("chakra", f.chakra); n.put("shield", f.shield);
                ObjectNode st = n.putObject("statuses");
                f.statuses.forEach((k, v) -> {
                    ObjectNode sv = st.putObject(k.name());
                    sv.put("magnitude", v.magnitude()); sv.put("remainingTurns", v.remainingTurns());
                });
                ObjectNode cd = n.putObject("cooldowns");
                f.cooldowns.forEach((k, v) -> cd.put(String.valueOf(k), v));
            }
            ArrayNode log = root.putArray("log");
            for (BattleEvent e : s.log) {
                ObjectNode n = log.addObject();
                n.put("round", e.round()); n.put("seq", e.seq()); n.put("type", e.type());
                n.put("actorId", e.actorId()); n.put("targetId", e.targetId());
                n.put("jutsuName", e.jutsuName()); n.put("value", e.value()); n.put("detail", e.detail());
            }
            return MAPPER.writeValueAsString(root);
        } catch (Exception e) { throw new IllegalStateException("Falha ao serializar batalha", e); }
    }

    public static BattleState fromJson(String json) {
        try {
            JsonNode root = MAPPER.readTree(json);
            BattleState s = new BattleState(root.get("rngSeed").asLong());
            s.round = root.get("round").asInt();
            s.turnIndex = root.get("turnIndex").asInt();
            s.expectedSeq = root.get("expectedSeq").asInt();
            s.comboCount = root.get("comboCount").asInt();
            s.lastTargetId = root.hasNonNull("lastTargetId") ? root.get("lastTargetId").asText() : null;
            s.lastAttackerTeam = root.hasNonNull("lastAttackerTeam") ? root.get("lastAttackerTeam").asText() : null;
            s.finished = root.get("finished").asBoolean();
            s.winnerTeam = root.hasNonNull("winnerTeam") ? root.get("winnerTeam").asText() : null;
            s.result = root.hasNonNull("result") ? root.get("result").asText() : null;
            root.get("turnOrder").forEach(n -> s.turnOrder.add(n.asText()));
            for (JsonNode n : root.get("fighters")) {
                Fighter f = new Fighter(n.get("id").asText(), n.get("name").asText(), n.get("team").asText(),
                        Element.valueOf(n.get("element").asText()), n.get("maxHp").asInt(), n.get("maxChakra").asInt(),
                        n.get("attack").asInt(), n.get("defense").asInt(), n.get("speed").asInt());
                f.hp = n.get("hp").asInt(); f.chakra = n.get("chakra").asInt(); f.shield = n.get("shield").asInt();
                n.get("statuses").fields().forEachRemaining(e -> f.statuses.put(StatusType.valueOf(e.getKey()),
                        new Fighter.StatusInstance(StatusType.valueOf(e.getKey()),
                                e.getValue().get("magnitude").asInt(), e.getValue().get("remainingTurns").asInt())));
                n.get("cooldowns").fields().forEachRemaining(e -> f.cooldowns.put(Long.parseLong(e.getKey()), e.getValue().asInt()));
                s.fighters.add(f);
            }
            for (JsonNode n : root.get("log")) {
                s.log.add(new BattleEvent(n.get("round").asInt(), n.get("seq").asInt(), n.get("type").asText(),
                        n.hasNonNull("actorId") ? n.get("actorId").asText() : null,
                        n.hasNonNull("targetId") ? n.get("targetId").asText() : null,
                        n.hasNonNull("jutsuName") ? n.get("jutsuName").asText() : null,
                        n.get("value").asInt(), n.get("detail").asText()));
            }
            return s;
        } catch (Exception e) { throw new IllegalStateException("Falha ao desserializar batalha", e); }
    }

    public static String logToJson(BattleState s) {
        try {
            ArrayList<Object> list = new ArrayList<>();
            for (BattleEvent e : s.log) {
                list.add(java.util.Map.of("round", e.round(), "seq", e.seq(), "type", e.type(),
                        "actorId", e.actorId() == null ? "" : e.actorId(),
                        "targetId", e.targetId() == null ? "" : e.targetId(),
                        "jutsuName", e.jutsuName() == null ? "" : e.jutsuName(),
                        "value", e.value(), "detail", e.detail() == null ? "" : e.detail()));
            }
            return MAPPER.writeValueAsString(list);
        } catch (Exception e) { throw new IllegalStateException("Falha ao serializar log", e); }
    }
}
