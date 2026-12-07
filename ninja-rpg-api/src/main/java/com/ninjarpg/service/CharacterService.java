package com.ninjarpg.service;

import com.ninjarpg.config.NotificationService;
import com.ninjarpg.domain.model.PlayerCharacter;
import com.ninjarpg.domain.model.PlayerEquipment;
import com.ninjarpg.dto.CharacterDto;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/** Personagens do jogador: listagem, time ativo (4), level-up e equipar. */
@Service
public class CharacterService {
    private final PlayerCharacterRepository playerCharacters;
    private final PlayerEquipmentRepository playerEquipment;
    private final EquipmentRepository equipment;
    private final UserRepository users;
    private final WalletService wallet;
    private final ProgressionService progression;
    private final NotificationService notifications;

    public CharacterService(PlayerCharacterRepository playerCharacters, PlayerEquipmentRepository playerEquipment,
                            EquipmentRepository equipment, UserRepository users, WalletService wallet,
                            ProgressionService progression, NotificationService notifications) {
        this.playerCharacters = playerCharacters; this.playerEquipment = playerEquipment; this.equipment = equipment;
        this.users = users; this.wallet = wallet; this.progression = progression; this.notifications = notifications;
    }

    public List<CharacterDto> list(Long userId) {
        return progression.toDtoList(playerCharacters.findByUserIdOrderByTeamSlotAsc(userId));
    }

    @Transactional
    public List<CharacterDto> setTeam(Long userId, List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > ProgressionService.TEAM_SIZE)
            throw new ApiException("TIME_INVALIDO", "O time precisa de 1 a 4 personagens");
        if (ids.stream().distinct().count() != ids.size()) throw new ApiException("TIME_INVALIDO", "Personagem repetido no time");
        List<PlayerCharacter> owned = playerCharacters.findByUserIdOrderByTeamSlotAsc(userId);
        for (PlayerCharacter pc : owned) {
            int idx = ids.indexOf(pc.getId());
            pc.setTeamSlot(idx >= 0 ? idx + 1 : null);
            playerCharacters.save(pc);
        }
        for (Long id : ids) {
            if (owned.stream().noneMatch(pc -> pc.getId().equals(id)))
                throw new ApiException("PERSONAGEM_NAO_ENCONTRADO", "Personagem " + id + " não pertence a você");
        }
        return list(userId);
    }

    @Transactional
    public CharacterDto levelUp(Long userId, Long playerCharacterId, String idempotencyKey) {
        PlayerCharacter pc = playerCharacters.findById(playerCharacterId)
                .orElseThrow(() -> new ApiException("PERSONAGEM_NAO_ENCONTRADO", "Personagem não encontrado", HttpStatus.NOT_FOUND));
        if (!pc.getUser().getId().equals(userId)) throw new ApiException("PERSONAGEM_DE_OUTRO_JOGADOR", "Personagem não é seu", HttpStatus.FORBIDDEN);
        int cost = progression.levelUpCost(pc.getLevel());
        wallet.spendGold(userId, cost, "Level-up " + pc.getCharacter().getName() + " Nv " + (pc.getLevel() + 1), idempotencyKey);
        pc.setXp(pc.getXp() + progression.xpToNext(pc.getLevel()));
        while (pc.getXp() >= progression.xpToNext(pc.getLevel())) {
            pc.setXp(pc.getXp() - progression.xpToNext(pc.getLevel()));
            pc.setLevel(pc.getLevel() + 1);
        }
        playerCharacters.save(pc);
        notifications.notifyUser(userId, "LEVEL_UP", Map.of("characterId", pc.getId(), "level", pc.getLevel()));
        return progression.toDto(pc);
    }

    @Transactional
    public void equip(Long userId, Long playerEquipmentId, Long playerCharacterId) {
        PlayerEquipment pe = playerEquipment.findById(playerEquipmentId)
                .orElseThrow(() -> new ApiException("EQUIPAMENTO_NAO_ENCONTRADO", "Equipamento não encontrado", HttpStatus.NOT_FOUND));
        if (!pe.getUser().getId().equals(userId)) throw new ApiException("EQUIPAMENTO_DE_OUTRO_JOGADOR", "Equipamento não é seu", HttpStatus.FORBIDDEN);
        PlayerCharacter pc = playerCharacters.findById(playerCharacterId)
                .orElseThrow(() -> new ApiException("PERSONAGEM_NAO_ENCONTRADO", "Personagem não encontrado", HttpStatus.NOT_FOUND));
        if (!pc.getUser().getId().equals(userId)) throw new ApiException("PERSONAGEM_DE_OUTRO_JOGADOR", "Personagem não é seu", HttpStatus.FORBIDDEN);
        // Desequipa outro item do mesmo slot neste personagem
        for (PlayerEquipment other : playerEquipment.findByPlayerCharacterId(playerCharacterId)) {
            if (other.getEquipment().getSlot().equals(pe.getEquipment().getSlot()) && !other.getId().equals(pe.getId())) {
                other.setPlayerCharacter(null);
                playerEquipment.save(other);
            }
        }
        pe.setPlayerCharacter(pc);
        playerEquipment.save(pe);
    }

    public List<Map<String, Object>> listEquipment(Long userId) {
        return playerEquipment.findByUserId(userId).stream().map(pe -> {
            Map<String, Object> m = new java.util.HashMap<>();
            m.put("id", pe.getId()); m.put("name", pe.getEquipment().getName());
            m.put("slot", pe.getEquipment().getSlot()); m.put("bonusHp", pe.getEquipment().getBonusHp());
            m.put("bonusAttack", pe.getEquipment().getBonusAttack()); m.put("bonusDefense", pe.getEquipment().getBonusDefense());
            m.put("bonusSpeed", pe.getEquipment().getBonusSpeed()); m.put("upgradeLevel", pe.getUpgradeLevel());
            m.put("equippedOn", pe.getPlayerCharacter() == null ? null : pe.getPlayerCharacter().getId());
            return m;
        }).toList();
    }
}
