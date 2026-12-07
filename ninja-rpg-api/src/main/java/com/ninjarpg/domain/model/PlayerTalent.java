package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.time.Instant;

@Entity @Table(name = "player_talents")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@IdClass(PlayerTalent.PlayerTalentId.class)
public class PlayerTalent {
    @Id @Column(name = "player_character_id") private Long playerCharacterId;
    @Id @Column(name = "talent_id") private Long talentId;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
    public static class PlayerTalentId implements Serializable { private Long playerCharacterId; private Long talentId; }
}
