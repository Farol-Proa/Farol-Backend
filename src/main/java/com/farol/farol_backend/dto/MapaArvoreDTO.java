package com.farol.farol_backend.dto;

import java.time.LocalDate;
import java.util.List;
import tools.jackson.databind.JsonNode;

public record MapaArvoreDTO(Long id, String titulo, String descricao, String status, LocalDate prazo,
                            String prioridade, List<Ilha> etapas, List<Conexao> conexoes,
                            DestinoFinal destinoFinal) {
    public record DestinoFinal(double x, double y, Long etapaId) {}
    public record Ilha(Long id, String titulo, String descricao, int ordem, double posicaoX, double posicaoY,
                       JsonNode conteudo, boolean concluida, int progresso, List<Tarefa> tarefas, List<Topico> topicos) {}
    public record Tarefa(Long id, String titulo, String descricao, boolean concluida, boolean obrigatoria,
                         String origemCriacao, java.time.LocalDateTime prazo, int ordem) {}
    public record Topico(Long id, String chave, String titulo, String descricao, boolean concluido, boolean obrigatorio, int ordem) {}
    public record Conexao(Long id, Long origemEtapaId, Long destinoEtapaId) {}
}
