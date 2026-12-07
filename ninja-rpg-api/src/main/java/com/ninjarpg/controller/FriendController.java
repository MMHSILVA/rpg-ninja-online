package com.ninjarpg.controller;

import com.ninjarpg.domain.model.Friendship;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.SocialService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1/friends")
public class FriendController {
    private final SocialService social;
    private final AuthContext auth;
    public FriendController(SocialService social, AuthContext auth) { this.social = social; this.auth = auth; }
    @PostMapping("/requests")
    public Map<String, String> request(@RequestBody Map<String, Long> body) {
        social.requestFriend(auth.currentUserId(), body.get("userId"));
        return Map.of("status", "ok");
    }
    @PostMapping("/{id}/accept")
    public Map<String, String> accept(@PathVariable Long id) {
        social.acceptFriend(auth.currentUserId(), id);
        return Map.of("status", "ok");
    }
    @DeleteMapping("/{id}")
    public Map<String, String> remove(@PathVariable Long id) {
        social.removeFriend(auth.currentUserId(), id);
        return Map.of("status", "ok");
    }
    @GetMapping
    public List<Friendship> list() { return social.listFriends(auth.currentUserId()); }
}
