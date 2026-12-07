package com.ninjarpg.repository;

import com.ninjarpg.domain.model.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    boolean existsByIdempotencyKey(String key);
}
