package com.farol.farol_backend.service.ai;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class AiNotConfiguredException extends ResponseStatusException {
    public static final String CODE = "AI_NOT_CONFIGURED";
    public static final String MESSAGE = "Nenhum provedor de inteligência artificial está configurado no servidor.";

    public AiNotConfiguredException() { super(HttpStatus.SERVICE_UNAVAILABLE, MESSAGE); }
}
