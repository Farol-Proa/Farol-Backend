package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;

public interface AiProvider {

    String getNome();

    boolean estaDisponivel();

    MapaIaResponseDTO gerarMapa(GerarMapaIaRequestDTO request);

    default RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request) {
        MapaIaResponseDTO mapa = gerarMapa(request);
        return new RespostaIaCompletaDTO(mapa, 0, 0, getNome(), getNome(), null);
    }
}
