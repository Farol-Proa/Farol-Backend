package com.farol.farol_backend.dto.ai;

import tools.jackson.databind.JsonNode;
import java.util.List;

public record MapaIaResponseDTO(
        String titulo,
        String descricao,
        Integer prazoDias,
        List<IlhaIaDTO> ilhas,
        List<ConexaoIaDTO> conexoes
) {
    public record IlhaIaDTO(
            String tempId,
            String titulo,
            String descricao,
            Integer ordem,
            Double posicaoX,
            Double posicaoY,
            JsonNode conteudo,
            List<TopicoIaDTO> topicos,
            List<TarefaIaDTO> tarefas
    ) {}

    public record TopicoIaDTO(
            String titulo,
            String descricao,
            Boolean obrigatorio
    ) {}

    public record TarefaIaDTO(
            String titulo,
            String descricao,
            Boolean obrigatoria,
            Integer diasAposInicio
    ) {}

    public record ConexaoIaDTO(
            String origemTempId,
            String destinoTempId
    ) {}
}
