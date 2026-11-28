package com.farol.farol_backend.dto;

import java.time.LocalDate;

public record DiaHistoricoDTO(
        LocalDate data,
        String diaSemana,
        String status, // 'concluido', 'pendente_hoje', 'perdido', 'futuro'
        boolean concluiu,
        boolean hoje
) {}
