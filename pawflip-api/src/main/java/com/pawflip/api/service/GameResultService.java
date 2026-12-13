package com.pawflip.api.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.pawflip.api.dao.GameResultDAO;
import com.pawflip.api.dao.GameResultDAO.DifficultyAggregate;
import com.pawflip.api.dto.DifficultyStats;
import com.pawflip.api.dto.GameResultRequest;
import com.pawflip.api.dto.GameResultResponse;
import com.pawflip.api.dto.PlayerStatsResponse;
import com.pawflip.api.model.Difficulty;
import com.pawflip.api.model.GameResult;

@Service
public class GameResultService {

    /** Result of a submission: the stored game and whether it was newly created. */
    public record SubmitOutcome(GameResultResponse result, boolean created) {}

    /** Tolerated clock difference between the phone and the server. */
    private static final long MAX_CLOCK_SKEW_MINUTES = 5;

    private final GameResultDAO gameResultDAO;
    private final PlayerService playerService;
    private final int defaultHistoryLimit;
    private final int maxHistoryLimit;

    public GameResultService(GameResultDAO gameResultDAO,
                             PlayerService playerService,
                             @Value("${pawflip.history.default-limit:20}") int defaultHistoryLimit,
                             @Value("${pawflip.history.max-limit:100}") int maxHistoryLimit) {

        this.gameResultDAO = gameResultDAO;
        this.playerService = playerService;
        this.defaultHistoryLimit = defaultHistoryLimit;
        this.maxHistoryLimit = maxHistoryLimit;
    }

    public SubmitOutcome submit(int playerId, GameResultRequest request) {

        playerService.findPlayer(playerId);

        String clientResultId = request.clientResultId() == null
            || request.clientResultId().isBlank()
                ? null
                : request.clientResultId().trim();

        if (clientResultId != null) {
            Optional<GameResult> existing =
                gameResultDAO.findByClientResultId(playerId, clientResultId);

            if (existing.isPresent()) {
                return new SubmitOutcome(GameResultResponse.from(existing.get()), false);
            }
        }

        validate(request);

        GameResult result = new GameResult(
            0L,
            playerId,
            null,
            clientResultId,
            request.difficulty(),
            request.score(),
            request.moves(),
            request.matchedPairs(),
            request.difficulty().getTotalPairs(),
            request.elapsedSeconds(),
            resolvePlayedAt(request.playedAt())
        );

        long resultId;

        try {
            resultId = gameResultDAO.insert(result);
        } catch (DuplicateKeyException e) {
            // The same clientResultId was submitted twice at the same moment
            GameResult stored = gameResultDAO.findByClientResultId(playerId, clientResultId)
                .orElseThrow(() -> e);
            return new SubmitOutcome(GameResultResponse.from(stored), false);
        }

        GameResult stored = gameResultDAO.findById(resultId)
            .orElseThrow(() -> new IllegalStateException("Saved result not found"));

        return new SubmitOutcome(GameResultResponse.from(stored), true);
    }

    public List<GameResultResponse> getHistory(int playerId, Difficulty difficulty, Integer limit) {

        int effectiveLimit = clampLimit(limit, defaultHistoryLimit, maxHistoryLimit);

        return gameResultDAO.findHistory(playerId, difficulty, effectiveLimit).stream()
            .map(GameResultResponse::from)
            .toList();
    }

    public PlayerStatsResponse getStats(int playerId) {

        playerService.findPlayer(playerId);

        Map<Difficulty, DifficultyAggregate> aggregates = new EnumMap<>(Difficulty.class);

        for (DifficultyAggregate aggregate : gameResultDAO.aggregateByDifficulty(playerId)) {
            aggregates.put(aggregate.difficulty(), aggregate);
        }

        List<DifficultyStats> perDifficulty = new ArrayList<>();
        int totalGames = 0;
        long totalTime = 0;
        int highScore = 0;

        for (Difficulty difficulty : Difficulty.values()) {

            DifficultyAggregate aggregate = aggregates.getOrDefault(difficulty,
                new DifficultyAggregate(difficulty, 0, 0, 0));

            GameResultResponse best = aggregate.gamesPlayed() == 0
                ? null
                : gameResultDAO.findBestResult(playerId, difficulty)
                    .map(GameResultResponse::from)
                    .orElse(null);

            perDifficulty.add(new DifficultyStats(
                difficulty,
                aggregate.gamesPlayed(),
                aggregate.highScore(),
                aggregate.totalPlayTimeSeconds(),
                best));

            totalGames += aggregate.gamesPlayed();
            totalTime += aggregate.totalPlayTimeSeconds();
            highScore = Math.max(highScore, aggregate.highScore());
        }

        return new PlayerStatsResponse(totalGames, totalTime, highScore, perDifficulty);
    }

    @Transactional
    public int resetStats(int playerId) {
        return gameResultDAO.deleteAllForPlayer(playerId);
    }

    /**
     * Rejects results the game could not have produced.
     * Scoring (same as the app): +100 per match, -10 per mismatch, never below 0.
     * So the final score is a multiple of 10 between
     * max(0, maxScore - 10 * mismatches) and maxScore.
     */
    static void validate(GameResultRequest request) {

        Difficulty difficulty = request.difficulty();
        int pairs = difficulty.getTotalPairs();

        if (request.matchedPairs() != pairs) {
            throw badRequest("Only completed games can be submitted: "
                + difficulty + " has " + pairs + " pairs, got " + request.matchedPairs());
        }

        if (request.moves() < pairs) {
            throw badRequest("Moves (" + request.moves()
                + ") cannot be fewer than the number of pairs (" + pairs + ")");
        }

        int mismatches = request.moves() - pairs;
        int maxScore = difficulty.getMaxScore();
        long lowest = (long) maxScore - (long) mismatches * Difficulty.MISMATCH_PENALTY;
        int minScore = (int) Math.max(0, lowest);

        if (request.score() > maxScore || request.score() < minScore
                || request.score() % Difficulty.MISMATCH_PENALTY != 0) {
            throw badRequest("Score " + request.score() + " is not possible with "
                + request.moves() + " moves on " + difficulty
                + " (expected a multiple of 10 between " + minScore + " and " + maxScore + ")");
        }
    }

    private static Instant resolvePlayedAt(Long playedAtMillis) {

        Instant now = Instant.now();

        if (playedAtMillis == null) {
            return now.truncatedTo(ChronoUnit.MILLIS);
        }

        if (playedAtMillis <= 0) {
            throw badRequest("playedAt must be a positive epoch time in milliseconds");
        }

        Instant playedAt = Instant.ofEpochMilli(playedAtMillis);

        if (playedAt.isAfter(now.plus(MAX_CLOCK_SKEW_MINUTES, ChronoUnit.MINUTES))) {
            throw badRequest("playedAt cannot be in the future");
        }

        return playedAt;
    }

    static int clampLimit(Integer requested, int defaultLimit, int maxLimit) {

        if (requested == null) {
            return defaultLimit;
        }

        if (requested < 1) {
            throw badRequest("limit must be at least 1");
        }

        return Math.min(requested, maxLimit);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
