package com.ninjarpg.repository;

import com.ninjarpg.domain.model.Battle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BattleRepository extends JpaRepository<Battle, java.util.UUID> {
    java.util.List<Battle> findByAttackerIdOrderByCreatedAtDesc(Long attackerId);
}
