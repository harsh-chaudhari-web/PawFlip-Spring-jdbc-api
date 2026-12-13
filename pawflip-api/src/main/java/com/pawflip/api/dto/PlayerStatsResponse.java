package com.pawflip.api.dto;

import java.util.List;

public record PlayerStatsResponse(
    int totalGames,
    long totalPlayTimeSeconds,
    int highScore,
    List<DifficultyStats> difficulties
) {}
