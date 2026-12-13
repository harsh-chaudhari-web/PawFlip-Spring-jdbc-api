package com.pawflip.api.model;

import java.time.Instant;

/**
 * A completed game stored in the game_results table.
 * Accuracy and star rules match the Android app's GameResult class.
 */
public record GameResult(
    long resultId,
    int playerId,
    String username,
    String clientResultId,
    Difficulty difficulty,
    int score,
    int moves,
    int matchedPairs,
    int totalPairs,
    int elapsedSeconds,
    Instant playedAt
) {

    public boolean isCompleted() {
        return matchedPairs == totalPairs;
    }

    /** Matched pairs as a percentage of moves (one move = two cards flipped). */
    public double accuracy() {

        if (moves == 0) {
            return 0.0;
        }

        return (matchedPairs * 100.0) / moves;
    }

    public int stars() {

        if (!isCompleted()) {
            return 0;
        }

        double accuracy = accuracy();

        if (accuracy >= 60.0) {
            return 3;
        }

        if (accuracy >= 40.0) {
            return 2;
        }

        return 1;
    }
}
