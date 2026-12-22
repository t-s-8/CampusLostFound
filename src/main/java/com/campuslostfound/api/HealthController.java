package com.campuslostfound.api;

import com.campuslostfound.dao.UserDAO;
import com.campuslostfound.database.DatabaseConnection;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {
    private final UserDAO users;
    private final long startedAt = System.currentTimeMillis();

    public HealthController(UserDAO users) { this.users = users; }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        String database = databaseState();
        body.put("database", database);
        body.put("admin", "down".equals(database) ? "unknown" : adminState());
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

    private String adminState() {
        try {
            return users.countAdmins() > 0 ? "yes" : "no";
        } catch (RuntimeException ex) {
            return "unknown";
        }
    }
}
