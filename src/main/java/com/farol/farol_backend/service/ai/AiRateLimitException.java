package com.farol.farol_backend.service.ai;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Exceção disparada quando a Google Gemini API retorna HTTP 429 (Too Many Requests),
 * preservando de forma segura o tempo indicado no cabeçalho Retry-After sem vazar
 * dados sensíveis ou detalhes internos do provedor.
 */
public class AiRateLimitException extends ResponseStatusException {

    private final Long retryAfterSeconds;

    public AiRateLimitException(String reason, Long retryAfterSeconds) {
        super(HttpStatus.TOO_MANY_REQUESTS, reason);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public Long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
