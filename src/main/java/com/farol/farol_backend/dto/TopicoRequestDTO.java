package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TopicoRequestDTO(@NotBlank @Size(max=180) String titulo, String descricao, Boolean obrigatorio, Integer ordem) {}
