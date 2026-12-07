package com.ninjarpg.repository;

import com.ninjarpg.domain.model.SummonLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SummonLogRepository extends JpaRepository<SummonLog, Long> {
    java.util.List<SummonLog> findByUserIdOrderByCreatedAtDesc(Long userId);
}
