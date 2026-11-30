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
            List<TarefaIaDTO> tarefas,
            QuizIaDTO quiz
    ) {
        public IlhaIaDTO(String tempId, String titulo, String descricao, Integer ordem, Double posicaoX,
                         Double posicaoY, JsonNode conteudo, List<TopicoIaDTO> topicos, List<TarefaIaDTO> tarefas) {
            this(tempId, titulo, descricao, ordem, posicaoX, posicaoY, conteudo, topicos, tarefas, null);
        }
    }

    public record QuizIaDTO(String titulo, String descricao, List<PerguntaIaDTO> perguntas) {}
    public record PerguntaIaDTO(String enunciado, List<AlternativaIaDTO> alternativas,
                                Integer alternativaCorretaIndice, String explicacao) {}
    public record AlternativaIaDTO(String texto) {}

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
