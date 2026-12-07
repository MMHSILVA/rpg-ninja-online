package com.ninjarpg.repository;

import com.ninjarpg.domain.model.PlayerJutsu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlayerJutsuRepository extends JpaRepository<PlayerJutsu, Long> {
    java.util.List<PlayerJutsu> findByPlayerCharacterId(Long playerCharacterId);
}
