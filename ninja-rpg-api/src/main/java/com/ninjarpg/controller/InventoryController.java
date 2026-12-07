package com.ninjarpg.controller;

import com.ninjarpg.domain.model.InventoryItem;
import com.ninjarpg.domain.model.PlayerEquipment;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.InventoryService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/inventory")
public class InventoryController {
    private final InventoryService inventory;
    private final AuthContext auth;
    public InventoryController(InventoryService inventory, AuthContext auth) { this.inventory = inventory; this.auth = auth; }
    @GetMapping
    public List<InventoryItem> list() { return inventory.list(auth.currentUserId()); }
    @PostMapping("/{id}/upgrade")
    public java.util.Map<String, Object> upgrade(@PathVariable Long id, @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        PlayerEquipment pe = inventory.upgrade(auth.currentUserId(), id, key);
        return java.util.Map.of("id", pe.getId(), "upgradeLevel", pe.getUpgradeLevel(), "name", pe.getEquipment().getName());
    }
}
