package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.ConexaoEtapas;

public record ConexaoResponseDTO(Long id, Long origemEtapaId, Long destinoEtapaId) {
    public ConexaoResponseDTO(ConexaoEtapas c) { this(c.getId(), c.getOrigem().getId(), c.getDestino().getId()); }
}
