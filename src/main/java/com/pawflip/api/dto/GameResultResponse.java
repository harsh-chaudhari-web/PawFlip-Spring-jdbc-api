package com.pawflip.api.dto;

import java.time.Instant;

import com.pawflip.api.model.Difficulty;
import com.pawflip.api.model.GameResult;

public record GameResultResponse(
    long resultId,
    String clientResultId,
    Difficulty difficulty,
    int score,
    int moves,
    int matchedPairs,
    int totalPairs,
    int elapsedSeconds,
    double accuracy,
    int stars,
    Instant playedAt
) {

    public static GameResultResponse from(GameResult result) {
        return new GameResultResponse(
            result.resultId(),
            result.clientResultId(),
            result.difficulty(),
            result.score(),
            result.moves(),
            result.matchedPairs(),
            result.totalPairs(),
            result.elapsedSeconds(),
            round1(result.accuracy()),
            result.stars(),
            result.playedAt()
        );
    }

    static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
