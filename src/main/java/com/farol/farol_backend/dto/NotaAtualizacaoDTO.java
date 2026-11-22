package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record NotaAtualizacaoDTO(
        @NotBlank @Size(max = 200) String titulo,
        @NotNull JsonNode conteudo,
        Long objetivoId,
        Long etapaId,
        @NotNull @PositiveOrZero Long revisao) {}
