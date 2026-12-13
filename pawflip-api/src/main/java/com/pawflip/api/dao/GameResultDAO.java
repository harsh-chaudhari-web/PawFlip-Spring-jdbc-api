package com.pawflip.api.dao;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.pawflip.api.model.Difficulty;
import com.pawflip.api.model.GameResult;

@Repository
public class GameResultDAO {

    /** Per-difficulty totals for one player. */
    public record DifficultyAggregate(
        Difficulty difficulty,
        int gamesPlayed,
        int highScore,
        long totalPlayTimeSeconds
    ) {}

    private static final String RESULT_COLUMNS = """
        g.result_id, g.player_id, p.username, g.client_result_id, g.difficulty,
        g.score, g.moves, g.matched_pairs, g.total_pairs, g.elapsed_seconds, g.played_at
        """;

    /** Same ranking as the app's LeaderboardSorter: score desc, moves asc, time asc, newest first. */
    private static final String RANKING_ORDER =
        "score DESC, moves ASC, elapsed_seconds ASC, played_at DESC, result_id DESC";

    private static final RowMapper<GameResult> RESULT_MAPPER = (rs, rowNum) -> new GameResult(
        rs.getLong("result_id"),
        rs.getInt("player_id"),
        rs.getString("username"),
        rs.getString("client_result_id"),
        Difficulty.valueOf(rs.getString("difficulty")),
        rs.getInt("score"),
        rs.getInt("moves"),
        rs.getInt("matched_pairs"),
        rs.getInt("total_pairs"),
        rs.getInt("elapsed_seconds"),
        rs.getTimestamp("played_at").toInstant()
    );

    private final JdbcTemplate jdbcTemplate;

    public GameResultDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Inserts a result and returns the generated result_id. */
    public long insert(GameResult result) {

        String sql = """
            INSERT INTO game_results
            (player_id, client_result_id, difficulty, score, moves,
             matched_pairs, total_pairs, elapsed_seconds, played_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                sql, new String[] { "result_id" });
            ps.setInt(1, result.playerId());
            ps.setString(2, result.clientResultId());
            ps.setString(3, result.difficulty().name());
            ps.setInt(4, result.score());
            ps.setInt(5, result.moves());
            ps.setInt(6, result.matchedPairs());
            ps.setInt(7, result.totalPairs());
            ps.setInt(8, result.elapsedSeconds());
            ps.setTimestamp(9, Timestamp.from(result.playedAt()));
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();

        if (key == null) {
            throw new IllegalStateException("Result id was not generated");
        }

        return key.longValue();
    }

    public Optional<GameResult> findById(long resultId) {

        return jdbcTemplate.query(
            "SELECT " + RESULT_COLUMNS + """
            FROM game_results g JOIN players p ON p.player_id = g.player_id
            WHERE g.result_id = ?
            """,
            RESULT_MAPPER, resultId).stream().findFirst();
    }

    public Optional<GameResult> findByClientResultId(int playerId, String clientResultId) {

        return jdbcTemplate.query(
            "SELECT " + RESULT_COLUMNS + """
            FROM game_results g JOIN players p ON p.player_id = g.player_id
            WHERE g.player_id = ? AND g.client_result_id = ?
            """,
            RESULT_MAPPER, playerId, clientResultId).stream().findFirst();
    }

    /** A player's games, newest first, optionally filtered by difficulty. */
    public List<GameResult> findHistory(int playerId, Difficulty difficulty, int limit) {

        StringBuilder sql = new StringBuilder("SELECT ").append(RESULT_COLUMNS).append("""
            FROM game_results g JOIN players p ON p.player_id = g.player_id
            WHERE g.player_id = ?
            """);

        List<Object> args = new ArrayList<>();
        args.add(playerId);

        if (difficulty != null) {
            sql.append(" AND g.difficulty = ?");
            args.add(difficulty.name());
        }

        sql.append(" ORDER BY g.played_at DESC, g.result_id DESC LIMIT ?");
        args.add(limit);

        return jdbcTemplate.query(sql.toString(), RESULT_MAPPER, args.toArray());
    }

    public Optional<GameResult> findBestResult(int playerId, Difficulty difficulty) {

        return jdbcTemplate.query(
            "SELECT " + RESULT_COLUMNS + """
            FROM game_results g JOIN players p ON p.player_id = g.player_id
            WHERE g.player_id = ? AND g.difficulty = ?
            ORDER BY g.score DESC, g.moves ASC, g.elapsed_seconds ASC,
                     g.played_at DESC, g.result_id DESC
            LIMIT 1
            """,
            RESULT_MAPPER, playerId, difficulty.name()).stream().findFirst();
    }

    public List<DifficultyAggregate> aggregateByDifficulty(int playerId) {

        return jdbcTemplate.query("""
            SELECT difficulty,
                   COUNT(*)                         AS games_played,
                   COALESCE(MAX(score), 0)           AS high_score,
                   COALESCE(SUM(elapsed_seconds), 0) AS total_time
            FROM game_results
            WHERE player_id = ?
            GROUP BY difficulty
            """,
            (rs, rowNum) -> new DifficultyAggregate(
                Difficulty.valueOf(rs.getString("difficulty")),
                rs.getInt("games_played"),
                rs.getInt("high_score"),
                rs.getLong("total_time")),
            playerId);
    }

    /** Global leaderboard: each player's single best game for the difficulty. */
    public List<GameResult> findLeaderboard(Difficulty difficulty, int limit) {

        String sql = "SELECT * FROM (SELECT " + RESULT_COLUMNS + """
                   , ROW_NUMBER() OVER (
                       PARTITION BY g.player_id
                       ORDER BY g.score DESC, g.moves ASC, g.elapsed_seconds ASC,
                                g.played_at DESC, g.result_id DESC
                     ) AS player_rank
              FROM game_results g JOIN players p ON p.player_id = g.player_id
              WHERE g.difficulty = ?
            ) ranked
            WHERE ranked.player_rank = 1
            ORDER BY
            """ + RANKING_ORDER + " LIMIT ?";

        return jdbcTemplate.query(sql, RESULT_MAPPER, difficulty.name(), limit);
    }

    public int deleteAllForPlayer(int playerId) {

        return jdbcTemplate.update(
            "DELETE FROM game_results WHERE player_id = ?", playerId);
    }
}
