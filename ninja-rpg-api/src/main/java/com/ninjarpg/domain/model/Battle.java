package com.ninjarpg.domain.model;

import com.ninjarpg.domain.enums.BattleType;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "battles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Battle {
    @Id private UUID id;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private BattleType type;
    @Column(name = "attacker_id", nullable = false) private Long attackerId;
    @Column(name = "defender_id") private Long defenderId;
    @Column(name = "stage_id") private Long stageId;
    @Column(name = "rng_seed", nullable = false) private long rngSeed;
    @Column(length = 20) private String result; // A, B, DRAW ou null (em andamento)
    @Column(name = "log", columnDefinition = "TEXT") private String log; // JSON dos BattleEvents
    @Column(name = "state", columnDefinition = "TEXT") private String state; // JSON do estado atual (para retomar)
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
