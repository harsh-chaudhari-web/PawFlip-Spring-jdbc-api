package com.pawflip.api.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Returns 200 when the database is reachable, 503 otherwise. */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> checkHealth() {

        Map<String, String> body = new LinkedHashMap<>();
        body.put("application", "PawFlip API");
        body.put("status", "Running");

        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            body.put("database", "Connected");
            return ResponseEntity.ok(body);

        } catch (DataAccessException e) {
            body.put("database", "Disconnected");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        }
    }
}
