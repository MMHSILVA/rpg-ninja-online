package com.ninjarpg.service;

import com.ninjarpg.domain.model.Mission;
import com.ninjarpg.domain.model.PlayerMission;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.MissionRepository;
import com.ninjarpg.repository.PlayerMissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** Missões diárias: renovam à meia-noite de Brasília (UTC-3), via period_key = data. */
@Service
public class MissionService {
    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");
    private final MissionRepository missions;
    private final PlayerMissionRepository playerMissions;
    private final WalletService wallet;

    public MissionService(MissionRepository missions, PlayerMissionRepository playerMissions, WalletService wallet) {
        this.missions = missions; this.playerMissions = playerMissions; this.wallet = wallet;
    }

    public static String todayKey() { return LocalDate.now(BRASILIA).toString(); }

    public List<PlayerMission> listForUser(Long userId) {
        String key = todayKey();
        var existing = playerMissions.findByUserIdAndPeriodKey(userId, key);
        if (!existing.isEmpty()) return existing;
        for (Mission m : missions.findByType("DAILY")) {
            playerMissions.save(PlayerMission.builder().userId(userId).missionId(m.getId()).periodKey(key).progress(0).build());
        }
        return playerMissions.findByUserIdAndPeriodKey(userId, key);
    }

    /** Progresso por evento de domínio (BattleService/SummonService publicam, sem acoplamento direto). */
    @Transactional
    public void recordProgress(Long userId, String goalType, int amount) {
        String key = todayKey();
        listForUser(userId);
        for (PlayerMission pm : playerMissions.findByUserIdAndPeriodKey(userId, key)) {
            Mission m = missions.findById(pm.getMissionId()).orElse(null);
            if (m != null && m.getGoalType().equals(goalType) && pm.getClaimedAt() == null) {
                pm.setProgress(Math.min(m.getTarget(), pm.getProgress() + amount));
                playerMissions.save(pm);
            }
        }
    }

    @Transactional
    public String claim(Long userId, Long missionId) {
        String key = todayKey();
        var id = new PlayerMission.PlayerMissionId(userId, missionId, key);
        PlayerMission pm = playerMissions.findById(id)
                .orElseThrow(() -> new ApiException("MISSAO_NAO_ENCONTRADA", "Missão não encontrada"));
        Mission m = missions.findById(missionId).orElseThrow(() -> new ApiException("MISSAO_NAO_ENCONTRADA", "Missão não encontrada"));
        // Coleta atômica: claimed_at só pode ser preenchido uma vez (condição IS NULL na prática via checagem + transação)
        if (pm.getClaimedAt() != null) throw new ApiException("RECOMPENSA_JA_COLETADA", "Recompensa já coletada");
        if (pm.getProgress() < m.getTarget()) throw new ApiException("MISSAO_INCOMPLETA", "Missão ainda incompleta");
        pm.setClaimedAt(Instant.now());
        playerMissions.save(pm);
        String[] parts = m.getReward().split(":");
        if (parts[0].equals("GOLD")) wallet.gainGold(userId, Long.parseLong(parts[1]), "Missão: " + m.getName(), "mission:" + userId + ":" + missionId + ":" + key);
        else if (parts[0].equals("FREE_GEMS")) wallet.gainGems(userId, Long.parseLong(parts[1]), 0, "Missão: " + m.getName(), "mission:" + userId + ":" + missionId + ":" + key);
        return m.getReward();
    }
}
