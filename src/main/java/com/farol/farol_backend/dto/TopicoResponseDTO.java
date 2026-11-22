package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.Topico;

public record TopicoResponseDTO(Long id, String chave, Long etapaId, String titulo, String descricao, boolean obrigatorio, boolean concluido, int ordem) {
    public TopicoResponseDTO(Topico t) { this(t.getId(), t.getChave(), t.getEtapa().getId(), t.getTitulo(), t.getDescricao(), t.getObrigatorio(), t.getConcluido(), t.getOrdem()); }
}
