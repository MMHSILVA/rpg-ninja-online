package com.ninjarpg.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

/** Registro genérico de idempotência para POSTs que gastam/concedem algo. */
@Entity @Table(name = "idempotency_keys")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IdempotencyRecord {
    @Id @Column(name = "idempotency_key", length = 100) private String key;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(length = 200) private String scope;
    @Column(columnDefinition = "TEXT") private String response;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @PrePersist void prePersist() { if (createdAt == null) createdAt = Instant.now(); }
}
