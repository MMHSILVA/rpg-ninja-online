package com.ninjarpg.repository;

import com.ninjarpg.domain.model.PlayerMission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlayerMissionRepository extends JpaRepository<PlayerMission, PlayerMission.PlayerMissionId> {
    java.util.List<PlayerMission> findByUserIdAndPeriodKey(Long userId, String periodKey);
}
