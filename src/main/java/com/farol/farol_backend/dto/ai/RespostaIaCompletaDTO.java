package com.farol.farol_backend.dto.ai;

public record RespostaIaCompletaDTO(
        MapaIaResponseDTO mapa,
        int tokensEntrada,
        int tokensSaida,
        String modelo,
        String provedor,
        String respostaBrutaJson
) {
    public int getTotalTokens() {
        return tokensEntrada + tokensSaida;
    }
}
