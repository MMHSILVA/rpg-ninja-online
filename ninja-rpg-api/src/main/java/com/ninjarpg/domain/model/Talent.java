package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "talents")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Talent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "character_id", nullable = false) private GameCharacter character;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_id") private Talent parent;
    @Column(nullable = false, length = 80) private String name;
    @Column(nullable = false) private int cost;
    @Column(name = "effect_type", nullable = false, length = 30) private String effectType;
    @Column(nullable = false) private int magnitude;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
