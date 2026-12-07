package com.ninjarpg.dto;
import java.util.List;
public record CharacterDto(long playerCharacterId, long characterId, String name, String village, String element, String rarity, int level, int xp, int xpToNext, int starRank, Integer teamSlot, boolean main, int hp, int chakra, int attack, int defense, int speed, List<JutsuDto> jutsus) {}