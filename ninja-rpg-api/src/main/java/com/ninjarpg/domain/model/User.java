package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name = "users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 50) private String username;
    @Column(nullable = false, unique = true, length = 120) private String email;
    @Column(nullable = false, name = "password_hash") private String passwordHash;
    @Column(nullable = false) private long gold = 500;
    @Column(name = "free_gems", nullable = false) private long freeGems = 50;
    @Column(name = "premium_gems", nullable = false) private long premiumGems = 0;
    @Column(name = "account_level", nullable = false) private int accountLevel = 1;
    @Version private long version;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
