package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "messages")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 20) private String type; // DIRECT, CLAN
    @Column(name = "sender_id", nullable = false) private Long senderId;
    @Column(name = "recipient_id") private Long recipientId;
    @Column(name = "clan_id") private Long clanId;
    @Column(nullable = false, length = 300) private String body;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
