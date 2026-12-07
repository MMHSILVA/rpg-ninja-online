package com.ninjarpg.controller;

import com.ninjarpg.dto.BattleStateDto;
import com.ninjarpg.service.ArenaService;
import com.ninjarpg.service.AuthContext;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1/arena")
public class ArenaController {
    private final ArenaService arena;
    private final AuthContext auth;
    public ArenaController(ArenaService arena, AuthContext auth) { this.arena = arena; this.auth = auth; }
    @GetMapping("/opponents")
    public List<Map<String, Object>> opponents() { return arena.opponents(auth.currentUserId()); }
    @PostMapping("/attack")
    public BattleStateDto attack(@RequestBody Map<String, Long> body) {
        return arena.attack(auth.currentUserId(), body.get("opponentId"));
    }
    @PutMapping("/defense")
    public Map<String, String> defense(@RequestBody Map<String, List<Long>> body) {
        arena.setDefenseTeam(auth.currentUserId(), body.get("playerCharacterIds"));
        return Map.of("status", "ok");
    }
}
