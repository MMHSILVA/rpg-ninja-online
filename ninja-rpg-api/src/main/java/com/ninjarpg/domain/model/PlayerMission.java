package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.time.Instant;

@Entity @Table(name = "player_missions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@IdClass(PlayerMission.PlayerMissionId.class)
public class PlayerMission {
    @Id @Column(name = "user_id") private Long userId;
    @Id @Column(name = "mission_id") private Long missionId;
    @Id @Column(name = "period_key", length = 20) private String periodKey; // ex: 2026-12-07
    @Column(nullable = false) private int progress = 0;
    @Column(name = "claimed_at") private Instant claimedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
    public static class PlayerMissionId implements Serializable { private Long userId; private Long missionId; private String periodKey; }
}
