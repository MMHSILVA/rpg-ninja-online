package com.ninjarpg.repository;

import com.ninjarpg.domain.model.SummonBanner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SummonBannerRepository extends JpaRepository<SummonBanner, Long> {

}
