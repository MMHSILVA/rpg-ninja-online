package com.ninjarpg.dto;
public record SummonResponse(long characterId, String name, String rarity, boolean duplicate, int pityCount) {}