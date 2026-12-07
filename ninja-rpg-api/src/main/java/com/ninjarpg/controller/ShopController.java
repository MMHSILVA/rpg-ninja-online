package com.ninjarpg.controller;

import com.ninjarpg.domain.model.ShopItem;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.ShopService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1/shop")
public class ShopController {
    private final ShopService shop;
    private final AuthContext auth;
    public ShopController(ShopService shop, AuthContext auth) { this.shop = shop; this.auth = auth; }
    @GetMapping
    public List<ShopItem> list() { return shop.list(); }
    @PostMapping("/{id}/buy")
    public Map<String, String> buy(@PathVariable Long id, @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        shop.buy(auth.currentUserId(), id, key);
        return Map.of("status", "ok");
    }
}
