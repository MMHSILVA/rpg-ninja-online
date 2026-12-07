package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;
import java.time.Instant;

@Entity @Table(name = "friendships")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@IdClass(Friendship.FriendshipId.class)
public class Friendship {
    @Id @Column(name = "user_a") private Long userA;
    @Id @Column(name = "user_b") private Long userB;
    @Column(nullable = false, length = 20) private String status = "PENDING"; // PENDING, ACCEPTED
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @EqualsAndHashCode
    public static class FriendshipId implements Serializable { private Long userA; private Long userB; }
}
