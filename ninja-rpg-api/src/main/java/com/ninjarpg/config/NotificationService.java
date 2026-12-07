package com.ninjarpg.config;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/** Envia notificações para /user/queue/events. Tipos: ARENA_ATTACKED, BATTLE_FINISHED, LEVEL_UP. */
@Service
public class NotificationService {
    private final SimpMessagingTemplate messaging;

    public NotificationService(SimpMessagingTemplate messaging) { this.messaging = messaging; }

    public void notifyUser(Long userId, String type, Map<String, Object> payload) {
        var body = new java.util.HashMap<String, Object>(payload);
        body.put("type", type);
        messaging.convertAndSendToUser(String.valueOf(userId), "/queue/events", body);
    }
}
