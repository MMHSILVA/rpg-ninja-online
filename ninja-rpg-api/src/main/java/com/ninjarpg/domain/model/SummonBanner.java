package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "summon_banners")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SummonBanner {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 80) private String name;
    @Column(nullable = false, length = 20) private String type; // PERMANENT, EVENT
    @Column(name = "cost_currency", nullable = false, length = 20) private String costCurrency;
    @Column(name = "cost_amount", nullable = false) private int costAmount;
    @Column(columnDefinition = "TEXT") private String rates; // JSON {"COMUM":60,"RARA":30,"EPICA":9,"LENDARIA":1}
    @Column(name = "start_at") private Instant startAt;
    @Column(name = "end_at") private Instant endAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
