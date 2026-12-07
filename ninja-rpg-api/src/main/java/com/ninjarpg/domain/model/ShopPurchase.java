package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "shop_purchases")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ShopPurchase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "shop_item_id", nullable = false) private Long shopItemId;
    @Column(nullable = false) private int quantity = 1;
    @Column(name = "period_key", length = 20) private String periodKey;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
