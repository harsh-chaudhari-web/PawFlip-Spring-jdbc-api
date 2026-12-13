package com.pawflip.api.dao;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SessionDAO {

    private final JdbcTemplate jdbcTemplate;

    public SessionDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void saveSession(String tokenHash, int playerId, Instant expiresAt) {

        jdbcTemplate.update("""
            INSERT INTO player_sessions (token_hash, player_id, expires_at)
            VALUES (?, ?, ?)
            """,
            tokenHash, playerId, Timestamp.from(expiresAt));
    }

    /** Returns the owner of the token if the session exists and has not expired. */
    public Optional<Integer> findActivePlayerId(String tokenHash, Instant now) {

        List<Integer> ids = jdbcTemplate.queryForList("""
            SELECT player_id FROM player_sessions
            WHERE token_hash = ? AND expires_at > ?
            """,
            Integer.class, tokenHash, Timestamp.from(now));

        return ids.stream().findFirst();
    }

    public int deleteSession(String tokenHash) {

        return jdbcTemplate.update(
            "DELETE FROM player_sessions WHERE token_hash = ?", tokenHash);
    }

    public int deleteExpiredSessions(Instant now) {

        return jdbcTemplate.update(
            "DELETE FROM player_sessions WHERE expires_at <= ?", Timestamp.from(now));
    }
}
