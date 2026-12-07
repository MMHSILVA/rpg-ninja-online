package com.ninjarpg.repository;

import com.ninjarpg.domain.model.PityCounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PityCounterRepository extends JpaRepository<PityCounter, PityCounter.PityCounterId> {

}
