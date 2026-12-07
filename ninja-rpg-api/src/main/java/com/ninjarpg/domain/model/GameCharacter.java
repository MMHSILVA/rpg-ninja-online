package com.ninjarpg.domain.model;

import com.ninjarpg.domain.enums.Element;
import com.ninjarpg.domain.enums.Rarity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "characters")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GameCharacter {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 80) private String name;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "village_id") private Village village;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Element element;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Rarity rarity;
    @Column(name = "base_hp", nullable = false) private int baseHp;
    @Column(name = "base_chakra", nullable = false) private int baseChakra;
    @Column(name = "base_attack", nullable = false) private int baseAttack;
    @Column(name = "base_defense", nullable = false) private int baseDefense;
    @Column(name = "base_speed", nullable = false) private int baseSpeed;
    @Column(length = 500) private String description;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
