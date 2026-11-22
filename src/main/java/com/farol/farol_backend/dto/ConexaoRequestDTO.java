package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotNull;

public record ConexaoRequestDTO(@NotNull Long origemEtapaId, @NotNull Long destinoEtapaId) {}
