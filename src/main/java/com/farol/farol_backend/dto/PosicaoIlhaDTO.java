package com.farol.farol_backend.dto;
import jakarta.validation.constraints.NotNull;
public record PosicaoIlhaDTO(@NotNull Double x, @NotNull Double y) {}
