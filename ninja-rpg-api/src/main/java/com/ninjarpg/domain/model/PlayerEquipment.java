package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "player_equipment")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlayerEquipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "equipment_id", nullable = false) private Equipment equipment;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "player_character_id") private PlayerCharacter playerCharacter;
    @Column(name = "upgrade_level", nullable = false) private int upgradeLevel = 0;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
