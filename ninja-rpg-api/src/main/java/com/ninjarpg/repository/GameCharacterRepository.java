package com.ninjarpg.repository;

import com.ninjarpg.domain.model.GameCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GameCharacterRepository extends JpaRepository<GameCharacter, Long> {
    java.util.List<GameCharacter> findAllByOrderByIdAsc();
}
