package com.ninjarpg.domain.combat;

/** Um evento do log da batalha (vai para battles.log, permite replay). */
public record BattleEvent(int round, int seq, String type, String actorId, String targetId,
                          String jutsuName, int value, String detail) {}
