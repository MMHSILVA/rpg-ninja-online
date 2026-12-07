package com.ninjarpg.repository;

import com.ninjarpg.domain.model.PlayerCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlayerCharacterRepository extends JpaRepository<PlayerCharacter, Long> {
    java.util.List<PlayerCharacter> findByUserIdOrderByTeamSlotAsc(Long userId);
    java.util.List<PlayerCharacter> findByUserIdAndTeamSlotIsNotNullOrderByTeamSlotAsc(Long userId);
    java.util.Optional<PlayerCharacter> findByUserIdAndCharacterId(Long userId, Long characterId);
}
