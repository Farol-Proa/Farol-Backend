package com.farol.farol_backend.dto;

public record MarcoProximoDTO(
        int dias,
        String titulo,
        String descricao,
        int diasRestantes
) {}
