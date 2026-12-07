package com.ninjarpg.dto;
import java.util.*;
public record BattleStateDto(String battleId, int round, int expectedSeq, int comboCount, boolean finished, String winnerTeam, String currentActorId, List<Map<String,Object>> fighters, List<Map<String,Object>> log) {}