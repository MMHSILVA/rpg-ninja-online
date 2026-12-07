package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "campaign_stages")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CampaignStage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private int chapter;
    @Column(name = "stage_order", nullable = false) private int stageOrder;
    @Column(nullable = false, length = 100) private String name;
    @Column(name = "enemy_team", columnDefinition = "TEXT", nullable = false) private String enemyTeam; // JSON: [{"characterId":1,"level":2},...]
    @Column(name = "reward_xp", nullable = false) private int rewardXp;
    @Column(name = "reward_gold", nullable = false) private int rewardGold;
    @Column(name = "required_stage_id") private Long requiredStageId;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
