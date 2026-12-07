package com.ninjarpg.repository;

import com.ninjarpg.domain.model.StageProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StageProgressRepository extends JpaRepository<StageProgress, StageProgress.StageProgressId> {
    java.util.List<StageProgress> findByUserId(Long userId);
}
