package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.time.Instant;

@Entity @Table(name = "clan_members")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@IdClass(ClanMember.ClanMemberId.class)
public class ClanMember {
    @Id @Column(name = "clan_id") private Long clanId;
    @Id @Column(name = "user_id") private Long userId;
    @Column(nullable = false, length = 20) private String role = "MEMBER"; // LEADER, OFFICER, MEMBER
    @Column(name = "joined_at", nullable = false, updatable = false) private Instant joinedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) { createdAt = Instant.now(); joinedAt = createdAt; } }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
    public static class ClanMemberId implements Serializable { private Long clanId; private Long userId; }
}
