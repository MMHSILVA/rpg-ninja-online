package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "summon_log")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SummonLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "banner_id", nullable = false) private Long bannerId;
    @Column(name = "character_id", nullable = false) private Long characterId;
    @Column(nullable = false, length = 20) private String rarity;
    @Column(name = "pity_count", nullable = false) private int pityCount;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
