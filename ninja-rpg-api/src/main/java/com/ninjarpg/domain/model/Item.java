package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Item {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 20) private String type; // EQUIPMENT, MATERIAL, CONSUMABLE, FRAGMENT
    @Column(nullable = false, length = 80) private String name;
    @Column(nullable = false, length = 20) private String rarity;
    @Column(name = "set_id", length = 40) private String setId;
    @Column(name = "max_stack") private int maxStack = 99;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
