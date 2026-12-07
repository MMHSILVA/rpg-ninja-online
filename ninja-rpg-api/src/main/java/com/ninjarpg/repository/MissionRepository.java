package com.ninjarpg.repository;

import com.ninjarpg.domain.model.Mission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MissionRepository extends JpaRepository<Mission, Long> {
    java.util.List<Mission> findByType(String type);
}
