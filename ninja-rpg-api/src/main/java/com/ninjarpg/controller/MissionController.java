package com.ninjarpg.controller;

import com.ninjarpg.domain.model.PlayerMission;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.MissionService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1/missions")
public class MissionController {
    private final MissionService missions;
    private final AuthContext auth;
    public MissionController(MissionService missions, AuthContext auth) { this.missions = missions; this.auth = auth; }
    @GetMapping
    public List<PlayerMission> list() { return missions.listForUser(auth.currentUserId()); }
    @PostMapping("/{id}/claim")
    public Map<String, String> claim(@PathVariable Long id, @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        String reward = missions.claim(auth.currentUserId(), id);
        return Map.of("status", "ok", "reward", reward);
    }
}
