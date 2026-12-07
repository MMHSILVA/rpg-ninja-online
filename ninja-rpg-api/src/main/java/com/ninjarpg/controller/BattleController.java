package com.ninjarpg.controller;

import com.ninjarpg.dto.*;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.BattleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/battles")
public class BattleController {
    private final BattleService battles;
    private final AuthContext auth;
    public BattleController(BattleService battles, AuthContext auth) { this.battles = battles; this.auth = auth; }
    @PostMapping("/pve")
    public BattleStateDto startPve(@RequestBody Map<String, Long> body) {
        return battles.startPve(auth.currentUserId(), body.get("stageId"));
    }
    @PostMapping("/{id}/actions")
    public BattleStateDto action(@PathVariable UUID id, @Valid @RequestBody ActionRequest req) {
        return battles.applyAction(auth.currentUserId(), id, req);
    }
    @GetMapping("/{id}")
    public BattleStateDto get(@PathVariable UUID id) { return battles.getBattle(auth.currentUserId(), id); }
    @GetMapping("/{id}/replay")
    public List<Map<String, Object>> replay(@PathVariable UUID id) { return battles.replay(auth.currentUserId(), id); }
}
