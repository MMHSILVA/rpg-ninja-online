package com.ninjarpg.domain.model;

import com.ninjarpg.domain.enums.*;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "jutsus")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Jutsu {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "character_id", nullable = false) private GameCharacter character;
    @Column(nullable = false, length = 80) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private JutsuType type;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Element element;
    @Column(nullable = false) private int power;
    @Column(name = "chakra_cost", nullable = false) private int chakraCost;
    @Column(nullable = false) private int cooldown;
    @Enumerated(EnumType.STRING) @Column(name = "target_type", nullable = false, length = 20) private TargetType targetType;
    @Enumerated(EnumType.STRING) @Column(name = "status_type", length = 20) private StatusType statusType = StatusType.NONE;
    @Column(name = "status_magnitude") private int statusMagnitude;
    @Column(name = "status_duration") private int statusDuration;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
