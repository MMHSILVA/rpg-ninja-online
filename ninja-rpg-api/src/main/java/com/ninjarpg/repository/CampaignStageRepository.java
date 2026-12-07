package com.ninjarpg.repository;

import com.ninjarpg.domain.model.CampaignStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CampaignStageRepository extends JpaRepository<CampaignStage, Long> {
    java.util.List<CampaignStage> findAllByOrderByChapterAscStageOrderAsc();
}
