package com.ninjarpg.service;

import com.ninjarpg.domain.model.StageProgress;
import com.ninjarpg.dto.StageDto;
import com.ninjarpg.repository.CampaignStageRepository;
import com.ninjarpg.repository.StageProgressRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Campanha PvE: fase desbloqueada quando a anterior foi concluída (ou é a primeira). */
@Service
public class CampaignService {
    private final CampaignStageRepository stages;
    private final StageProgressRepository progress;

    public CampaignService(CampaignStageRepository stages, StageProgressRepository progress) {
        this.stages = stages; this.progress = progress;
    }

    public List<StageDto> listStages(Long userId) {
        Map<Long, StageProgress> done = progress.findByUserId(userId).stream()
                .collect(Collectors.toMap(StageProgress::getStageId, p -> p));
        var all = stages.findAllByOrderByChapterAscStageOrderAsc();
        return all.stream().map(s -> {
            boolean unlocked = s.getRequiredStageId() == null || done.containsKey(s.getRequiredStageId());
            int stars = done.containsKey(s.getId()) ? done.get(s.getId()).getStars() : 0;
            return new StageDto(s.getId(), s.getChapter(), s.getStageOrder(), s.getName(),
                    s.getRewardXp(), s.getRewardGold(), unlocked, stars);
        }).toList();
    }
}
