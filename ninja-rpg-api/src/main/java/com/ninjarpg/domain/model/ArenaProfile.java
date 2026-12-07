package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "arena_profiles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ArenaProfile {
    @Id @Column(name = "user_id") private Long userId;
    @Column(nullable = false) private int rating = 1000;
    @Column(nullable = false) private int wins = 0;
    @Column(nullable = false) private int losses = 0;
    @Column(name = "defense_team", columnDefinition = "TEXT") private String defenseTeam; // JSON: [playerCharacterId,...]
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
