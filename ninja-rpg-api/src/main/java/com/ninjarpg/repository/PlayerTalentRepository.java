package com.ninjarpg.repository;

import com.ninjarpg.domain.model.PlayerTalent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlayerTalentRepository extends JpaRepository<PlayerTalent, PlayerTalent.PlayerTalentId> {
    java.util.List<PlayerTalent> findByPlayerCharacterId(Long playerCharacterId);
}
