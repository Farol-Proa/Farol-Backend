package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.Nota;
import java.time.ZoneOffset;
import java.time.OffsetDateTime;
import tools.jackson.databind.JsonNode;

public record NotaResponseDTO(Long id, String titulo, JsonNode conteudo, Integer versaoConteudo,
                              Long revisao, Long objetivoId, Long etapaId,
                              OffsetDateTime criadoEm, OffsetDateTime atualizadoEm) {
    public NotaResponseDTO(Nota nota) {
        this(nota.getId(), nota.getTitulo(), nota.getConteudo(), nota.getVersaoConteudo(), nota.getRevisao(),
                nota.getObjetivo() == null ? null : nota.getObjetivo().getId(),
                nota.getEtapa() == null ? null : nota.getEtapa().getId(),
                nota.getCriadoEm().atOffset(ZoneOffset.UTC), nota.getAtualizadoEm().atOffset(ZoneOffset.UTC));
    }
}
