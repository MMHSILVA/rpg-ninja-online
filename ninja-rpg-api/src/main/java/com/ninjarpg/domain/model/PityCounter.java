package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.time.Instant;

@Entity @Table(name = "pity_counters")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@IdClass(PityCounter.PityCounterId.class)
public class PityCounter {
    @Id @Column(name = "user_id") private Long userId;
    @Id @Column(name = "banner_id") private Long bannerId;
    @Column(nullable = false) private int counter = 0;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
    public static class PityCounterId implements Serializable { private Long userId; private Long bannerId; }
}
