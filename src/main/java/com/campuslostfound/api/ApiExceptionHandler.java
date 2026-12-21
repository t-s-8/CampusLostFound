package com.campuslostfound.api;

import com.campuslostfound.exception.CampusLostFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("error", ex.getReason() == null ? "Request failed." : ex.getReason()));
    }

    @ExceptionHandler(CampusLostFoundException.class)
    public ResponseEntity<Map<String, String>> application(CampusLostFoundException ex) {
        String message = ex.getMessage();

        // Every DAO wraps its SQLException with a message starting "Database error".
        // That is a server-side outage, not something the visitor did, so it must not
        // come back as 400. The real cause goes to the log; the browser gets a 503 and
        // a sentence that says whose problem it is.
        if (message != null && message.startsWith("Database error")) {
            log.error("Database failure while serving a request: {}", message, ex);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "The database is not available right now. This is on us, not on you. Try again in a moment."));
        }

        return ResponseEntity.badRequest().body(Map.of("error", message == null ? "The request could not be completed." : message));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalid(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage() == null ? "Invalid request." : ex.getMessage()));
    }
}
