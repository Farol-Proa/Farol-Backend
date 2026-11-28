package com.farol.farol_backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record IntensivoDTO(
        int intensivoAtual,
        int recordePessoal,
        boolean concluiuHoje,
        LocalDateTime ultimaAtividade,
        List<DiaHistoricoDTO> ultimos7Dias,
        int nivelLuz,
        List<MarcoConquistaDTO> marcos,
        MarcoProximoDTO proximoMarco,
        MensagemMotivacionalDTO mensagem
) {}
