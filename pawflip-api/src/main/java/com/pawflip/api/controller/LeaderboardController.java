package com.pawflip.api.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.pawflip.api.dto.ApiResponse;
import com.pawflip.api.dto.LeaderboardResponse;
import com.pawflip.api.model.Difficulty;
import com.pawflip.api.service.LeaderboardService;

/** Public global leaderboard (no token needed). */
@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public ApiResponse<LeaderboardResponse> getLeaderboard(
            @RequestParam(defaultValue = "EASY") Difficulty difficulty,
            @RequestParam(required = false) Integer limit) {

        return ApiResponse.ok("Leaderboard",
            leaderboardService.getLeaderboard(difficulty, limit));
    }
}
