package com.farol.farol_backend.controller;

import java.util.Map;
import com.farol.farol_backend.service.ai.AiNotConfiguredException;
import com.farol.farol_backend.service.ai.AiTemporarilyUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(AiTemporarilyUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleAiTemporarilyUnavailable(AiTemporarilyUnavailableException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "codigo", AiTemporarilyUnavailableException.CODE,
                "erro", AiTemporarilyUnavailableException.MESSAGE));
    }

    @ExceptionHandler(AiNotConfiguredException.class)
    public ResponseEntity<Map<String, String>> handleAiNotConfigured(AiNotConfiguredException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "codigo", AiNotConfiguredException.CODE,
                "erro", AiNotConfiguredException.MESSAGE));
    }

    // Domain validation and ownership checks use IllegalArgumentException; keep them as client errors.
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidRequest(IllegalArgumentException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("erro", exception.getMessage()));
    }
}
