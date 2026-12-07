package com.ninjarpg.repository;

import com.ninjarpg.domain.model.Passive;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PassiveRepository extends JpaRepository<Passive, Long> {
    java.util.List<Passive> findByCharacterId(Long characterId);
}
