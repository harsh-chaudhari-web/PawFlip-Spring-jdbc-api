package com.pawflip.api.dto;

import java.time.Instant;

import com.pawflip.api.model.GameResult;

public record LeaderboardEntry(
    int rank,
    int playerId,
    String username,
    int score,
    int moves,
    int elapsedSeconds,
    double accuracy,
    int stars,
    Instant playedAt
) {

    public static LeaderboardEntry from(int rank, GameResult result) {
        return new LeaderboardEntry(
            rank,
            result.playerId(),
            result.username(),
            result.score(),
            result.moves(),
            result.elapsedSeconds(),
            GameResultResponse.round1(result.accuracy()),
            result.stars(),
            result.playedAt()
        );
    }
}
