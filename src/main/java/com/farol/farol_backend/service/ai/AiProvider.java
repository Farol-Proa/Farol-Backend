package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;

public interface AiProvider {

    String getNome();

    boolean estaDisponivel();

    MapaIaResponseDTO gerarMapa(GerarMapaIaRequestDTO request);
}
