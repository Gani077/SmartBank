package com.smartbank.controller;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/status")
public class DatabaseStatusController {
    private final JdbcTemplate jdbc;

    public DatabaseStatusController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/database")
    public ResponseEntity<Map<String, String>> databaseStatus() {
        try {
            if (Integer.valueOf(1).equals(jdbc.queryForObject("SELECT 1", Integer.class))) {
                return ResponseEntity.ok(Map.of("database", "UP"));
            }
        } catch (DataAccessException ignored) {
            // Do not expose database details or credentials through the HTTP response.
        }
        return ResponseEntity.status(503).body(Map.of("database", "DOWN"));
    }
}
