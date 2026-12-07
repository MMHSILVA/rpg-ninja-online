package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "shop_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ShopItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "item_id") private Item item;
    @Column(nullable = false, length = 20) private String currency; // GOLD, FREE_GEMS, PREMIUM_GEMS
    @Column(nullable = false) private int price;
    @Column(name = "limit_per_period") private Integer limitPerPeriod;
    @Column(length = 20) private String period; // DAILY, WEEKLY, EVENT
    private Integer stock;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
