package com.ninjarpg.service;

import com.ninjarpg.domain.model.InventoryItem;
import com.ninjarpg.domain.model.PlayerEquipment;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.InventoryItemRepository;
import com.ninjarpg.repository.PlayerEquipmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Inventário e aprimoramento de equipamentos (+0 a +15, no MVP sempre funciona). */
@Service
public class InventoryService {
    private final InventoryItemRepository inventory;
    private final PlayerEquipmentRepository playerEquipment;
    private final WalletService wallet;

    public InventoryService(InventoryItemRepository inventory, PlayerEquipmentRepository playerEquipment, WalletService wallet) {
        this.inventory = inventory; this.playerEquipment = playerEquipment; this.wallet = wallet;
    }

    public List<InventoryItem> list(Long userId) { return inventory.findByUserId(userId); }

    @Transactional
    public PlayerEquipment upgrade(Long userId, Long playerEquipmentId, String idempotencyKey) {
        PlayerEquipment pe = playerEquipment.findById(playerEquipmentId)
                .orElseThrow(() -> new ApiException("EQUIPAMENTO_NAO_ENCONTRADO", "Equipamento não encontrado"));
        if (!pe.getUser().getId().equals(userId)) throw new ApiException("EQUIPAMENTO_DE_OUTRO_JOGADOR", "Equipamento não é seu");
        if (pe.getUpgradeLevel() >= 15) throw new ApiException("NIVEL_MAXIMO", "Equipamento já está em +15");
        int cost = 100 * (pe.getUpgradeLevel() + 1);
        wallet.spendGold(userId, cost, "Aprimoramento " + pe.getEquipment().getName() + " +" + (pe.getUpgradeLevel() + 1), idempotencyKey);
        pe.setUpgradeLevel(pe.getUpgradeLevel() + 1);
        return playerEquipment.save(pe);
    }
}
