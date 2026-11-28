package com.farol.farol_backend.dto;

public record MarcoConquistaDTO(
        int dias,
        String titulo,
        String descricao,
        boolean desbloqueado
) {}
