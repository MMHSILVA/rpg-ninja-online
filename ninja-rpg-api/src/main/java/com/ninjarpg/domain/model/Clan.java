package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "clans")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Clan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 80) private String name;
    @Column(name = "leader_id", nullable = false) private Long leaderId;
    @Column(nullable = false) private int level = 1;
    @Column(length = 500) private String description;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
