package com.pawflip.api.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pawflip.api.dto.ApiResponse;
import com.pawflip.api.dto.PlayerResponse;
import com.pawflip.api.dto.PlayerStatsResponse;
import com.pawflip.api.dto.UpdateProfileRequest;
import com.pawflip.api.security.AuthInterceptor;
import com.pawflip.api.service.GameResultService;
import com.pawflip.api.service.PlayerService;

import jakarta.validation.Valid;

/** The logged-in player's profile and statistics. All endpoints require a token. */
@RestController
@RequestMapping("/api/players/me")
public class PlayerController {

    private final PlayerService playerService;
    private final GameResultService gameResultService;

    public PlayerController(PlayerService playerService, GameResultService gameResultService) {
        this.playerService = playerService;
        this.gameResultService = gameResultService;
    }

    @GetMapping
    public ApiResponse<PlayerResponse> getProfile(
            @RequestAttribute(AuthInterceptor.PLAYER_ID) int playerId) {

        return ApiResponse.ok("Player profile", playerService.getProfile(playerId));
    }

    @PatchMapping
    public ApiResponse<PlayerResponse> updateProfile(
            @RequestAttribute(AuthInterceptor.PLAYER_ID) int playerId,
            @Valid @RequestBody UpdateProfileRequest request) {

        return ApiResponse.ok("Profile updated", playerService.updateProfile(playerId, request));
    }

    @GetMapping("/stats")
    public ApiResponse<PlayerStatsResponse> getStats(
            @RequestAttribute(AuthInterceptor.PLAYER_ID) int playerId) {

        return ApiResponse.ok("Player statistics", gameResultService.getStats(playerId));
    }

    /** Deletes all of the player's game results (the app's "Reset statistics"). */
    @DeleteMapping("/stats")
    public ApiResponse<Void> resetStats(
            @RequestAttribute(AuthInterceptor.PLAYER_ID) int playerId) {

        int removed = gameResultService.resetStats(playerId);

        return ApiResponse.ok("Statistics reset (" + removed + " game(s) removed)");
    }
}
