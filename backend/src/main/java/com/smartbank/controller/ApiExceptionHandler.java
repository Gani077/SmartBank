package com.smartbank.controller;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String,String>> invalid(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", "Invalid request fields"));
    }
    @ExceptionHandler(org.springframework.dao.PessimisticLockingFailureException.class)
    public ResponseEntity<Map<String,String>> retry(org.springframework.dao.PessimisticLockingFailureException ex) {
        return ResponseEntity.status(409).body(Map.of("message", "Concurrent update; retry with the same request key"));
    }
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String,String>> status(ResponseStatusException ex) {
        String message = switch (ex.getStatusCode().value()) {
            case 400 -> "Invalid request";
            case 401 -> "Invalid credentials or session";
            case 403 -> "Access denied";
            case 404 -> "Resource not found";
            case 409 -> "Conflict";
            default -> "Request failed";
        };
        // Reasons are set by our own service code, never by SQL exceptions.
        if (ex.getReason() != null && ex.getStatusCode().value() != 401) message = ex.getReason();
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", message));
    }
}
