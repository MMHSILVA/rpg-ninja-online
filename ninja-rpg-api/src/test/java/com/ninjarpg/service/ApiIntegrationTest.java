package com.ninjarpg.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integração da API com H2 (Testcontainers não está disponível nesta VM: sem Docker).
 * O motor de combate é testado sem banco em BattleEngineTest; aqui vai o fluxo HTTP completo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Sql("/test-seed.sql")
class ApiIntegrationTest {

    @Autowired private MockMvc mvc;
    private final ObjectMapper mapper = new ObjectMapper();

    private String register() throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ren\",\"email\":\"ren@kairen.dev\",\"password\":\"senha123\"}"))
                .andExpect(status().isCreated()).andReturn();
        JsonNode json = mapper.readTree(r.getResponse().getContentAsString());
        assertEquals("ren", json.get("username").asText());
        assertEquals(500, json.get("gold").asLong());
        assertEquals(50, json.get("freeGems").asLong());
        return json.get("token").asText();
    }

    @Test
    void fluxoCompleto_cadastroTimeCampanhaBatalha() throws Exception {
        String token = register();

        // Cadastro duplicado -> 409
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ren2\",\"email\":\"ren@kairen.dev\",\"password\":\"senha123\"}"))
                .andExpect(status().isConflict());

        // Sem token -> 403
        mvc.perform(get("/api/v1/characters")).andExpect(status().isForbidden());

        // Personagens: 4 iniciais, time 1-4, principal Ren Kagura
        MvcResult charsRes = mvc.perform(get("/api/v1/characters")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        JsonNode chars = mapper.readTree(charsRes.getResponse().getContentAsString());
        assertEquals(4, chars.size());
        JsonNode main = chars.get(0);
        assertTrue(main.get("main").asBoolean());
        assertEquals("Ren Kagura", main.get("name").asText());
        assertEquals(1, main.get("teamSlot").asInt());
        assertFalse(main.get("jutsus").isEmpty());

        // Campanha: fase 1 desbloqueada
        MvcResult stagesRes = mvc.perform(get("/api/v1/campaign/stages")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        JsonNode stages = mapper.readTree(stagesRes.getResponse().getContentAsString());
        assertEquals(1, stages.size());
        assertTrue(stages.get(0).get("unlocked").asBoolean());

        // Batalha PvE: inicia, turno inicial é do time A
        MvcResult battleRes = mvc.perform(post("/api/v1/battles/pve")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stageId\":1}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode battle = mapper.readTree(battleRes.getResponse().getContentAsString());
        String battleId = battle.get("battleId").asText();
        assertEquals(1, battle.get("round").asInt());
        assertEquals(1, battle.get("expectedSeq").asInt());
        assertFalse(battle.get("finished").asBoolean());
        String currentActorId = battle.get("currentActorId").asText();
        JsonNode currentFighter = null;
        for (JsonNode f : battle.get("fighters")) if (f.get("id").asText().equals(currentActorId)) currentFighter = f;
        assertNotNull(currentFighter);
        assertEquals("A", currentFighter.get("team").asText());

        // Ação: o lutador atual usa seu primeiro jutsu no primeiro inimigo vivo
        long pcId = Long.parseLong(currentActorId.split(":")[1]);
        JsonNode pc = null;
        for (JsonNode c : chars) if (c.get("playerCharacterId").asLong() == pcId) pc = c;
        assertNotNull(pc);
        long jutsuId = pc.get("jutsus").get(0).get("id").asLong();
        String targetId = null;
        for (JsonNode f : battle.get("fighters")) {
            if (f.get("team").asText().equals("B") && f.get("alive").asBoolean()) { targetId = f.get("id").asText(); break; }
        }
        MvcResult actionRes = mvc.perform(post("/api/v1/battles/" + battleId + "/actions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actorId\":\"" + currentActorId + "\",\"jutsuId\":" + jutsuId
                                + ",\"targetId\":\"" + targetId + "\",\"actionSeq\":1}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode after = mapper.readTree(actionRes.getResponse().getContentAsString());
        assertTrue(after.get("expectedSeq").asInt() > 1);
        assertFalse(after.get("log").isEmpty());
        // Após a ação, a IA inimiga já jogou e a vez voltou para o time A (ou a batalha acabou)
        if (!after.get("finished").asBoolean()) {
            String nextActor = after.get("currentActorId").asText();
            JsonNode next = null;
            for (JsonNode f : after.get("fighters")) if (f.get("id").asText().equals(nextActor)) next = f;
            assertNotNull(next);
            assertEquals("A", next.get("team").asText());
        }

        // Replay: log registrado
        MvcResult replayRes = mvc.perform(get("/api/v1/battles/" + battleId + "/replay")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        JsonNode replay = mapper.readTree(replayRes.getResponse().getContentAsString());
        assertFalse(replay.isEmpty());

        // Arena: sem oponentes com 1 único usuário
        MvcResult arenaRes = mvc.perform(get("/api/v1/arena/opponents")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        assertEquals(0, mapper.readTree(arenaRes.getResponse().getContentAsString()).size());

        // Missões diárias existem
        mvc.perform(get("/api/v1/missions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Invocação sem gemas suficientes -> 400 GEMAS_INSUFICIENTES (banner custa 100, usuário tem 50)
        MvcResult summonRes = mvc.perform(post("/api/v1/summon/1?times=1")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "teste-1"))
                .andExpect(status().isBadRequest()).andReturn();
        JsonNode summonErr = mapper.readTree(summonRes.getResponse().getContentAsString());
        assertEquals("GEMAS_INSUFICIENTES", summonErr.get("code").asText());

        // Login funciona com a mesma conta
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ren@kairen.dev\",\"password\":\"senha123\"}"))
                .andExpect(status().isOk());
    }
}
