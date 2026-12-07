package com.ninjarpg.controller;

import com.ninjarpg.dto.*;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.CharacterService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1")
public class CharacterController {
    private final CharacterService characters;
    private final AuthContext auth;
    public CharacterController(CharacterService characters, AuthContext auth) { this.characters = characters; this.auth = auth; }
    @GetMapping("/characters")
    public List<CharacterDto> list() { return characters.list(auth.currentUserId()); }
    @PutMapping("/team")
    public List<CharacterDto> setTeam(@Valid @RequestBody TeamRequest req) { return characters.setTeam(auth.currentUserId(), req.playerCharacterIds()); }
    @PostMapping("/characters/{id}/level-up")
    public CharacterDto levelUp(@PathVariable Long id, @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return characters.levelUp(auth.currentUserId(), id, key);
    }
    @PostMapping("/equipment/{id}/equip")
    public Map<String, String> equip(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        characters.equip(auth.currentUserId(), id, body.get("playerCharacterId"));
        return Map.of("status", "ok");
    }
    @GetMapping("/equipment")
    public List<Map<String, Object>> equipment() { return characters.listEquipment(auth.currentUserId()); }
}
