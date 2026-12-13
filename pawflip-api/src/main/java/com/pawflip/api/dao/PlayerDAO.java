package com.pawflip.api.dao;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.pawflip.api.model.Player;

@Repository
public class PlayerDAO {

    private static final String SELECT_PLAYER = """
        SELECT player_id, username, email, password_hash
        FROM players
        """;

    private static final RowMapper<Player> PLAYER_MAPPER = (rs, rowNum) -> new Player(
        rs.getInt("player_id"),
        rs.getString("username"),
        rs.getString("email"),
        rs.getString("password_hash")
    );

    private final JdbcTemplate jdbcTemplate;

    public PlayerDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Inserts a player and returns the generated player_id. */
    public int registerPlayer(Player player) {

        String sql = """
            INSERT INTO players (username, email, password_hash)
            VALUES (?, ?, ?)
            """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                sql, new String[] { "player_id" });
            ps.setString(1, player.getUsername());
            ps.setString(2, player.getEmail());
            ps.setString(3, player.getPasswordHash());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();

        if (key == null) {
            throw new IllegalStateException("Player id was not generated");
        }

        return key.intValue();
    }

    public Optional<Player> findByEmail(String email) {

        List<Player> players = jdbcTemplate.query(
            SELECT_PLAYER + " WHERE email = ?", PLAYER_MAPPER, email);

        return players.stream().findFirst();
    }

    public Optional<Player> findById(int playerId) {

        List<Player> players = jdbcTemplate.query(
            SELECT_PLAYER + " WHERE player_id = ?", PLAYER_MAPPER, playerId);

        return players.stream().findFirst();
    }

    public boolean existsByUsername(String username) {

        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM players WHERE LOWER(username) = LOWER(?)",
            Integer.class, username);

        return count != null && count > 0;
    }

    public boolean existsByUsernameForOtherPlayer(String username, int playerId) {

        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM players WHERE LOWER(username) = LOWER(?) AND player_id <> ?",
            Integer.class, username, playerId);

        return count != null && count > 0;
    }

    public int updateUsername(int playerId, String username) {

        return jdbcTemplate.update(
            "UPDATE players SET username = ? WHERE player_id = ?",
            username, playerId);
    }
}
