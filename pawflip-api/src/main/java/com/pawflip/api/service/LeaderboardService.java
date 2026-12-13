package com.pawflip.api.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.pawflip.api.dao.GameResultDAO;
import com.pawflip.api.dto.LeaderboardEntry;
import com.pawflip.api.dto.LeaderboardResponse;
import com.pawflip.api.model.Difficulty;
import com.pawflip.api.model.GameResult;

@Service
public class LeaderboardService {

    private final GameResultDAO gameResultDAO;
    private final int defaultLimit;
    private final int maxLimit;

    public LeaderboardService(GameResultDAO gameResultDAO,
                              @Value("${pawflip.leaderboard.default-limit:10}") int defaultLimit,
                              @Value("${pawflip.leaderboard.max-limit:50}") int maxLimit) {

        this.gameResultDAO = gameResultDAO;
        this.defaultLimit = defaultLimit;
        this.maxLimit = maxLimit;
    }

    /** Top players for a difficulty, one entry (their best game) per player. */
    public LeaderboardResponse getLeaderboard(Difficulty difficulty, Integer limit) {

        int effectiveLimit = GameResultService.clampLimit(limit, defaultLimit, maxLimit);

        List<GameResult> results = gameResultDAO.findLeaderboard(difficulty, effectiveLimit);
        List<LeaderboardEntry> entries = new ArrayList<>(results.size());

        for (int i = 0; i < results.size(); i++) {
            entries.add(LeaderboardEntry.from(i + 1, results.get(i)));
        }

        return new LeaderboardResponse(difficulty, entries);
    }
}
