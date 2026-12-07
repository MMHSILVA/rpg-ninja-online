package com.ninjarpg.dto;
public record AuthResponse(String token, String refreshToken, long userId, String username, long gold, long freeGems, long premiumGems) {}