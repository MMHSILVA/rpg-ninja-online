package com.ninjarpg.repository;

import com.ninjarpg.domain.model.Jutsu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JutsuRepository extends JpaRepository<Jutsu, Long> {
    java.util.List<Jutsu> findByCharacterIdOrderByIdAsc(Long characterId);
}
