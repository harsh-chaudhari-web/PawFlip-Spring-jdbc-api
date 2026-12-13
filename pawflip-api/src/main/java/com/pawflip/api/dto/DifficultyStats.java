package com.pawflip.api.dto;

import com.pawflip.api.model.Difficulty;

public record DifficultyStats(
    Difficulty difficulty,
    int gamesPlayed,
    int highScore,
    long totalPlayTimeSeconds,
    GameResultResponse bestResult
) {}
