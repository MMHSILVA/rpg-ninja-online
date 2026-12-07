package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "player_characters")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlayerCharacter {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "character_id", nullable = false) private GameCharacter character;
    @Column(nullable = false) private int level = 1;
    @Column(nullable = false) private int xp = 0;
    @Column(name = "star_rank", nullable = false) private int starRank = 1;
    @Column(name = "team_slot") private Integer teamSlot; // 1-4 ou nulo
    @Column(name = "is_main", nullable = false) private boolean main = false;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
