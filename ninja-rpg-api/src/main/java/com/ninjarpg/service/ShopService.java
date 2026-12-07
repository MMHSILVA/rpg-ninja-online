package com.ninjarpg.service;

import com.ninjarpg.domain.model.*;
import com.ninjarpg.exception.ApiException;
import com.ninjarpg.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** Loja: preço em ouro/gemas, limite por período, estoque opcional. */
@Service
public class ShopService {
    private final ShopItemRepository shopItems;
    private final ShopPurchaseRepository purchases;
    private final InventoryItemRepository inventory;
    private final WalletService wallet;

    public ShopService(ShopItemRepository shopItems, ShopPurchaseRepository purchases,
                       InventoryItemRepository inventory, WalletService wallet) {
        this.shopItems = shopItems; this.purchases = purchases; this.inventory = inventory; this.wallet = wallet;
    }

    public List<ShopItem> list() { return shopItems.findAll(); }

    @Transactional
    public void buy(Long userId, Long shopItemId, String idempotencyKey) {
        ShopItem item = shopItems.findById(shopItemId)
                .orElseThrow(() -> new ApiException("ITEM_NAO_ENCONTRADO", "Item da loja não encontrado"));
        String periodKey = item.getPeriod() == null ? "ALL" : switch (item.getPeriod()) {
            case "DAILY" -> LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString();
            case "WEEKLY" -> LocalDate.now(ZoneId.of("America/Sao_Paulo")).with(java.time.DayOfWeek.MONDAY).toString();
            default -> "EVENT";
        };
        if (item.getLimitPerPeriod() != null) {
            long bought = purchases.countByUserIdAndShopItemIdAndPeriodKey(userId, shopItemId, periodKey);
            if (bought >= item.getLimitPerPeriod()) throw new ApiException("LIMITE_DE_COMPRA", "Limite de compra deste período atingido");
        }
        if (item.getStock() != null && item.getStock() <= 0) throw new ApiException("SEM_ESTOQUE", "Item sem estoque");
        if (item.getCurrency().equals("GOLD")) wallet.spendGold(userId, item.getPrice(), "Loja: " + item.getItem().getName(), idempotencyKey);
        else wallet.spendGems(userId, item.getPrice(), "Loja: " + item.getItem().getName(), idempotencyKey);
        var inv = inventory.findByUserId(userId).stream()
                .filter(i -> i.getItem().getId().equals(item.getItem().getId())).findFirst();
        if (inv.isPresent()) { inv.get().setQuantity(inv.get().getQuantity() + 1); inventory.save(inv.get()); }
        else inventory.save(InventoryItem.builder().userId(userId).item(item.getItem()).quantity(1).build());
        if (item.getStock() != null) { item.setStock(item.getStock() - 1); shopItems.save(item); }
        purchases.save(ShopPurchase.builder().userId(userId).shopItemId(shopItemId).quantity(1).periodKey(periodKey).build());
    }
}
