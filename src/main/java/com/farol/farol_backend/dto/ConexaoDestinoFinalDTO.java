package com.farol.farol_backend.dto;

import jakarta.validation.constraints.Positive;

public record ConexaoDestinoFinalDTO(@Positive Long etapaId) {}
