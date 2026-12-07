package com.ninjarpg.dto;
public record JutsuDto(long id, String name, String type, String element, int power, int chakraCost, int cooldown, String targetType, String statusType, int level) {}