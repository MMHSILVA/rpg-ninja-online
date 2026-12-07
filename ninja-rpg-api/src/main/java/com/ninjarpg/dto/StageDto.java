package com.ninjarpg.dto;
public record StageDto(long id, int chapter, int stageOrder, String name, int rewardXp, int rewardGold, boolean unlocked, int stars) {}