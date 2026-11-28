package com.farol.farol_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class QuizDTOs {
    private QuizDTOs() {}

    public record Lista(Long id, String titulo, String descricao, int totalPerguntas) {}
    public record Detalhe(Long id, String titulo, String descricao, List<Pergunta> perguntas) {}
    public record Pergunta(String id, String enunciado, List<Alternativa> alternativas) {}
    public record Alternativa(String id, String texto) {}
    public record EnviarTentativa(List<Resposta> respostas) {}
    public record Resposta(String perguntaId, String alternativaId) {}
    public record Resultado(Long id, BigDecimal pontuacao, int acertos, int totalPerguntas,
                            List<Correcao> correcoes, LocalDateTime enviadoEm) {}
    public record Correcao(String perguntaId, String alternativaSelecionadaId, String alternativaCorretaId,
                           boolean correta, String explicacao) {}
    public record Historico(Long id, BigDecimal pontuacao, int acertos, int totalPerguntas, LocalDateTime enviadoEm) {}
}
