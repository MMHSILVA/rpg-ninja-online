package com.ninjarpg.controller;

import com.ninjarpg.domain.model.Message;
import com.ninjarpg.service.AuthContext;
import com.ninjarpg.service.SocialService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController @RequestMapping("/api/v1/messages")
public class MessageController {
    private final SocialService social;
    private final AuthContext auth;
    public MessageController(SocialService social, AuthContext auth) { this.social = social; this.auth = auth; }
    @GetMapping
    public List<Message> list(@RequestParam(required = false) Long clanId,
                              @RequestParam(required = false) Long userId) {
        if (clanId != null) return social.clanMessages(clanId);
        if (userId != null) return social.directMessages(auth.currentUserId(), userId);
        return List.of();
    }
    @PostMapping
    public Message send(@RequestBody Map<String, Object> body) {
        return social.sendMessage(auth.currentUserId(), (String) body.get("type"),
                body.get("recipientId") == null ? null : Long.valueOf(body.get("recipientId").toString()),
                body.get("clanId") == null ? null : Long.valueOf(body.get("clanId").toString()),
                (String) body.get("body"));
    }
}
