package com.ninjarpg.controller;

import com.ninjarpg.domain.model.Talent;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.TalentService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1/characters/{id}/talents")
public class TalentController {
    private final TalentService talents;
    private final AuthContext auth;
    public TalentController(TalentService talents, AuthContext auth) { this.talents = talents; this.auth = auth; }
    @GetMapping
    public List<Map<String, Object>> list(@PathVariable Long id) {
        return talents.listByCharacter(id).stream().map(t -> {
            Map<String, Object> m = new java.util.HashMap<>();
            m.put("id", t.getId()); m.put("name", t.getName()); m.put("cost", t.getCost());
            m.put("effectType", t.getEffectType()); m.put("magnitude", t.getMagnitude());
            m.put("parentId", t.getParent() == null ? null : t.getParent().getId());
            return m;
        }).toList();
    }
    @PostMapping("/{talentId}")
    public Map<String, String> unlock(@PathVariable Long id, @PathVariable Long talentId) {
        talents.unlock(auth.currentUserId(), id, talentId);
        return Map.of("status", "ok");
    }
    @PostMapping("/reset")
    public Map<String, String> reset(@PathVariable Long id) {
        talents.reset(auth.currentUserId(), id);
        return Map.of("status", "ok");
    }
}
