package com.ninjarpg.controller;

import com.ninjarpg.domain.model.Clan;
import com.ninjarpg.domain.model.ClanMember;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.ClanService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1/clans")
public class ClanController {
    private final ClanService clans;
    private final AuthContext auth;
    public ClanController(ClanService clans, AuthContext auth) { this.clans = clans; this.auth = auth; }
    @PostMapping
    public Clan create(@RequestBody Map<String, String> body) {
        return clans.create(auth.currentUserId(), body.get("name"), body.get("description"));
    }
    @PostMapping("/{id}/join")
    public Map<String, String> join(@PathVariable Long id) {
        clans.join(auth.currentUserId(), id);
        return Map.of("status", "ok");
    }
    @GetMapping
    public List<Clan> list() { return clans.listAll(); }
    @GetMapping("/{id}")
    public List<ClanMember> members(@PathVariable Long id) { return clans.listMembers(id); }
}
