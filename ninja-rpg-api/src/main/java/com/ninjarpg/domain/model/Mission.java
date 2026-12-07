package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "missions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Mission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 20) private String type; // DAILY, EVENT
    @Column(name = "goal_type", nullable = false, length = 40) private String goalType; // WIN_BATTLES, CLEAR_STAGES, SUMMONS
    @Column(nullable = false) private int target;
    @Column(nullable = false, length = 100) private String reward; // ex: "GOLD:200" ou "FREE_GEMS:10"
    @Column(nullable = false, length = 100) private String name;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
