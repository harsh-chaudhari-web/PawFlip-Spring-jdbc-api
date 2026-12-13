package com.pawflip.api.model;

import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonCreator;

/**
 * Game difficulty levels. Mirrors com.pawflip.memorymatch.models.Difficulty
 * in the Android app so that the server can validate submitted results.
 */
public enum Difficulty {

    EASY(4, 3),
    MEDIUM(4, 4),
    HARD(5, 4);

    public static final int POINTS_PER_MATCH = 100;
    public static final int MISMATCH_PENALTY = 10;

    private final int rows;
    private final int columns;

    Difficulty(int rows, int columns) {
        this.rows = rows;
        this.columns = columns;
    }

    public int getRows() {
        return rows;
    }

    public int getColumns() {
        return columns;
    }

    public int getTotalCards() {
        return rows * columns;
    }

    public int getTotalPairs() {
        return getTotalCards() / 2;
    }

    public int getMaxScore() {
        return getTotalPairs() * POINTS_PER_MATCH;
    }

    /** Case-insensitive lookup used for JSON bodies and query parameters. */
    @JsonCreator
    public static Difficulty fromValue(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                "Difficulty is required (EASY, MEDIUM or HARD)");
        }

        try {
            return Difficulty.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Invalid difficulty '" + value + "'. Use EASY, MEDIUM or HARD");
        }
    }
}
