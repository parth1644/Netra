package com.visionaid.controller;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightweight health-probe endpoint for mobile clients.
 *
 * <p>{@code GET /api/health} is intentionally permit-all so the app can verify
 * backend reachability before attempting JWT-protected calls.
 *
 * <p>Base path: {@code /api/health}
 */
@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
@Slf4j
public class HealthController {

    private final EntityManager entityManager;

    /**
     * Returns a summary of service statuses.
     *
     * <p>Response:
     * <pre>{@code
     * {
     *   "status":     "UP",
     *   "springBoot": "running",
     *   "database":   "connected",
     *   "aiEngine":   "http://localhost:8000",
     *   "version":    "1.0.0"
     * }
     * }</pre>
     *
     * @return health payload (always HTTP 200 — connectivity check only)
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        String dbStatus = checkDatabase();

        // Use LinkedHashMap to preserve field order in the JSON response
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status",     "UP");
        body.put("springBoot", "running");
        body.put("database",   dbStatus);
        body.put("aiEngine",   "http://localhost:8000");
        body.put("version",    "1.0.0");

        return ResponseEntity.ok(body);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Runs a minimal SQL query to confirm the datasource is reachable.
     *
     * @return {@code "connected"} on success, {@code "error: <message>"} otherwise
     */
    private String checkDatabase() {
        try {
            entityManager.createNativeQuery("SELECT 1").getSingleResult();
            return "connected";
        } catch (Exception ex) {
            log.warn("[HealthController] Database check failed: {}", ex.getMessage());
            return "error: " + ex.getMessage();
        }
    }
}
