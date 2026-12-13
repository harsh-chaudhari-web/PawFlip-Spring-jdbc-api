package com.pawflip.api.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.pawflip.api.dao.PlayerDAO;
import com.pawflip.api.dao.SessionDAO;
import com.pawflip.api.dto.AuthResponse;
import com.pawflip.api.dto.LoginRequest;
import com.pawflip.api.dto.PlayerResponse;
import com.pawflip.api.dto.RegisterRequest;
import com.pawflip.api.model.Player;
import com.pawflip.api.security.TokenService;

@Service
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final PlayerDAO playerDAO;
    private final SessionDAO sessionDAO;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final long tokenValidityDays;

    /**
     * Compared against when the email is unknown, so that a failed login
     * takes the same time whether or not the account exists.
     */
    private final String dummyPasswordHash;

    public AuthService(PlayerDAO playerDAO,
                       SessionDAO sessionDAO,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService,
                       @Value("${pawflip.auth.token-validity-days:7}") long tokenValidityDays) {

        this.playerDAO = playerDAO;
        this.sessionDAO = sessionDAO;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.tokenValidityDays = tokenValidityDays;
        this.dummyPasswordHash = passwordEncoder.encode("pawflip-dummy-password");
    }

    public PlayerResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());
        String username = request.username().trim();

        if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Password must not exceed 72 bytes");
        }

        if (playerDAO.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        if (playerDAO.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }

        Player player = new Player();
        player.setUsername(username);
        player.setEmail(email);
        player.setPasswordHash(passwordEncoder.encode(request.password()));

        try {
            player.setPlayerId(playerDAO.registerPlayer(player));
        } catch (DuplicateKeyException e) {
            // Two registrations raced past the checks above
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Username or email already exists");
        }

        return PlayerResponse.from(player);
    }

    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        Player player = playerDAO.findByEmail(email).orElse(null);

        String storedHash = player != null ? player.getPasswordHash() : dummyPasswordHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), storedHash);

        if (player == null || !passwordMatches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Invalid email or password");
        }

        String token = tokenService.generateToken();
        Instant expiresAt = Instant.now()
            .plus(tokenValidityDays, ChronoUnit.DAYS)
            .truncatedTo(ChronoUnit.MILLIS);

        sessionDAO.saveSession(tokenService.hash(token), player.getPlayerId(), expiresAt);

        return new AuthResponse(token, "Bearer", expiresAt, PlayerResponse.from(player));
    }

    public void logout(String token) {
        sessionDAO.deleteSession(tokenService.hash(token));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
