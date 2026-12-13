package com.pawflip.api.dto;

import java.util.List;

import com.pawflip.api.model.Difficulty;

public record LeaderboardResponse(
    Difficulty difficulty,
    List<LeaderboardEntry> entries
) {}
