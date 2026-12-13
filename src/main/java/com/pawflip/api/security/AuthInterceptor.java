package com.pawflip.api.security;

import java.time.Instant;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import com.pawflip.api.dao.SessionDAO;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Protects player endpoints. Expects the header
 *     Authorization: Bearer &lt;token from /api/auth/login&gt;
 * and stores the authenticated player's id as a request attribute.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String PLAYER_ID = "authenticatedPlayerId";
    public static final String TOKEN = "authenticatedToken";

    private static final String BEARER_PREFIX = "Bearer ";

    private final SessionDAO sessionDAO;
    private final TokenService tokenService;

    public AuthInterceptor(SessionDAO sessionDAO, TokenService tokenService) {
        this.sessionDAO = sessionDAO;
        this.tokenService = tokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) {

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header == null
                || !header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Missing or invalid Authorization header. Use: Bearer <token>");
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();

        if (token.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Missing authentication token");
        }

        int playerId = sessionDAO
            .findActivePlayerId(tokenService.hash(token), Instant.now())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Session expired or invalid. Please log in again"));

        request.setAttribute(PLAYER_ID, playerId);
        request.setAttribute(TOKEN, token);

        return true;
    }
}
