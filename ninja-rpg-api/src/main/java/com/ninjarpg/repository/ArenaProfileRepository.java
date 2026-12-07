package com.ninjarpg.repository;

import com.ninjarpg.domain.model.ArenaProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ArenaProfileRepository extends JpaRepository<ArenaProfile, Long> {
    java.util.List<ArenaProfile> findByUserIdNot(Long userId);
}
