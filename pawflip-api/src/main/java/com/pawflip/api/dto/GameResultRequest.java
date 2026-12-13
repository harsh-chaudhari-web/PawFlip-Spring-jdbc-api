package com.pawflip.api.dto;

import com.pawflip.api.model.Difficulty;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A completed game sent by the Android app.
 * Field names match the app's GameResult model.
 */
public record GameResultRequest(

    /** Optional UUID from the app (GameResult.getId()); makes retries safe. */
    @Size(max = 64, message = "clientResultId must be at most 64 characters")
    String clientResultId,

    @NotNull(message = "Difficulty is required (EASY, MEDIUM or HARD)")
    Difficulty difficulty,

    @NotNull(message = "Score is required")
    @Min(value = 0, message = "Score cannot be negative")
    Integer score,

    @NotNull(message = "Moves is required")
    @Min(value = 1, message = "Moves must be at least 1")
    @Max(value = 10000, message = "Moves is too large")
    Integer moves,

    @NotNull(message = "Matched pairs is required")
    @Min(value = 1, message = "Matched pairs must be at least 1")
    Integer matchedPairs,

    @NotNull(message = "Elapsed seconds is required")
    @Min(value = 0, message = "Elapsed seconds cannot be negative")
    @Max(value = 86400, message = "Elapsed seconds cannot exceed 24 hours")
    Integer elapsedSeconds,

    /** Optional: when the game was played, epoch milliseconds (GameResult.getPlayedAt()). */
    Long playedAt

) {}
