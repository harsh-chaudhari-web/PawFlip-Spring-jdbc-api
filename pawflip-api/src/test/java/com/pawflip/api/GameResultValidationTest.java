package com.pawflip.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.pawflip.api.model.Difficulty;
import com.pawflip.api.model.GameResult;

class GameResultValidationTest {

    private static GameResult result(Difficulty difficulty, int moves) {
        return new GameResult(1, 1, "p", null, difficulty, 0, moves,
            difficulty.getTotalPairs(), difficulty.getTotalPairs(), 10, Instant.now());
    }

    @Test
    void difficultyMatchesAndroidApp() {
        assertEquals(6, Difficulty.EASY.getTotalPairs());
        assertEquals(8, Difficulty.MEDIUM.getTotalPairs());
        assertEquals(10, Difficulty.HARD.getTotalPairs());
        assertEquals(1000, Difficulty.HARD.getMaxScore());
        assertEquals(Difficulty.MEDIUM, Difficulty.fromValue(" medium "));
    }

    @Test
    void starsFollowAccuracyThresholds() {
        assertEquals(3, result(Difficulty.EASY, 10).stars());  // 60%
        assertEquals(2, result(Difficulty.EASY, 15).stars());  // 40%
        assertEquals(1, result(Difficulty.EASY, 16).stars());  // 37.5%
    }
}
