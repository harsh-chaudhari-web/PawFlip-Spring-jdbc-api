package com.pawflip.api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.pawflip.api.dto.ApiResponse;
import com.pawflip.api.dto.GameResultRequest;
import com.pawflip.api.dto.GameResultResponse;
import com.pawflip.api.model.Difficulty;
import com.pawflip.api.security.AuthInterceptor;
import com.pawflip.api.service.GameResultService;
import com.pawflip.api.service.GameResultService.SubmitOutcome;

import jakarta.validation.Valid;

/** Submitting and listing the logged-in player's games. All endpoints require a token. */
@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameResultService gameResultService;

    public GameController(GameResultService gameResultService) {
        this.gameResultService = gameResultService;
    }

    /**
     * Saves a completed game. Returns 201 when stored, or 200 with the
     * existing record if the same clientResultId was already submitted.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<GameResultResponse>> submit(
            @RequestAttribute(AuthInterceptor.PLAYER_ID) int playerId,
            @Valid @RequestBody GameResultRequest request) {

        SubmitOutcome outcome = gameResultService.submit(playerId, request);

        if (outcome.created()) {
            return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Game result saved", outcome.result()));
        }

        return ResponseEntity.ok(ApiResponse.ok("Game result already saved", outcome.result()));
    }

    /** The player's game history, newest first. */
    @GetMapping
    public ApiResponse<List<GameResultResponse>> history(
            @RequestAttribute(AuthInterceptor.PLAYER_ID) int playerId,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) Integer limit) {

        return ApiResponse.ok("Game history",
            gameResultService.getHistory(playerId, difficulty, limit));
    }
}
