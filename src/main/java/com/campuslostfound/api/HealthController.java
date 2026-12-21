package com.campuslostfound.api;

import com.campuslostfound.database.DatabaseConnection;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Liveness check for the deployed service.
 *
 * <p>Always answers 200 while the process is running, even when the database is
 * down, so an external monitor can use it to keep a free hosting instance awake
 * without also alarming on a database problem. The database state is reported in
 * the body rather than in the status code: a monitor that cares can watch for the
 * word "up" in the response, and a monitor that only cares about the process
 * still gets a 200.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final long startedAt = System.currentTimeMillis();

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("database", databaseState());
        body.put("uptimeSeconds", (System.currentTimeMillis() - startedAt) / 1000);
        body.put("time", Instant.now().toString());
        return body;
    }

    private String databaseState() {
        try {
            return DatabaseConnection.isDatabaseAvailable() ? "up" : "down";
        } catch (RuntimeException ex) {
            return "down";
        }
    }
}
