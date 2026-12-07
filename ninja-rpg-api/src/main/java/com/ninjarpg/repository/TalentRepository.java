package com.ninjarpg.repository;

import com.ninjarpg.domain.model.Talent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TalentRepository extends JpaRepository<Talent, Long> {
    java.util.List<Talent> findByCharacterIdOrderByIdAsc(Long characterId);
}
