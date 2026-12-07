package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.time.Instant;

@Entity @Table(name = "stage_progress")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@IdClass(StageProgress.StageProgressId.class)
public class StageProgress {
    @Id @Column(name = "user_id") private Long userId;
    @Id @Column(name = "stage_id") private Long stageId;
    @Column(nullable = false) private int stars = 0;
    @Column(name = "cleared_at") private Instant clearedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
    public static class StageProgressId implements Serializable {
        private Long userId; private Long stageId;
    }
}
