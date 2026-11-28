package com.farol.farol_backend.service.ai;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class AiTemporarilyUnavailableException extends ResponseStatusException {
    public static final String CODE = "AI_TEMPORARILY_UNAVAILABLE";
    public static final String MESSAGE = "A geração de mapas está temporariamente indisponível. Nenhum mapa foi criado. Tente novamente em alguns minutos.";

    public AiTemporarilyUnavailableException() { super(HttpStatus.SERVICE_UNAVAILABLE, MESSAGE); }
}
