package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "equipment")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Equipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 80) private String name;
    @Column(nullable = false, length = 20) private String slot; // WEAPON, ARMOR, ACCESSORY
    @Column(name = "bonus_hp") private int bonusHp;
    @Column(name = "bonus_attack") private int bonusAttack;
    @Column(name = "bonus_defense") private int bonusDefense;
    @Column(name = "bonus_speed") private int bonusSpeed;
    @Column(name = "set_id", length = 40) private String setId;
    @Column(nullable = false) private int price;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
