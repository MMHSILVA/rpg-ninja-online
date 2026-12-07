package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "inventory_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class InventoryItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "item_id", nullable = false) private Item item;
    @Column(nullable = false) private int quantity = 1;
    @Column(name = "upgrade_level") private int upgradeLevel = 0;
    @Column(name = "equipped_on") private Long equippedOn;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
