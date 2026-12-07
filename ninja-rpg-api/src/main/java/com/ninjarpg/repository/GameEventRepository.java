package com.ninjarpg.repository;

import com.ninjarpg.domain.model.GameEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GameEventRepository extends JpaRepository<GameEvent, Long> {
    java.util.List<GameEvent> findByStartAtLessThanEqualAndEndAtGreaterThanEqual(java.time.Instant now1, java.time.Instant now2);
}
