package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "tentativas_quiz")
public class TentativaQuiz {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;
    @Column(name = "respostas_json", nullable = false, columnDefinition = "json")
    private String respostasJson;
    @Column(name = "resultado_json", nullable = false, columnDefinition = "json")
    private String resultadoJson;
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal pontuacao;
    @Column(nullable = false)
    private Integer acertos;
    @Column(name = "total_perguntas", nullable = false)
    private Integer totalPerguntas;
    @Column(name = "enviado_em", nullable = false, updatable = false)
    private LocalDateTime enviadoEm;

    @PrePersist void aoCriar() { enviadoEm = LocalDateTime.now(java.time.Clock.systemUTC()); }
    public Long getId() { return id; }
    public Quiz getQuiz() { return quiz; }
    public void setQuiz(Quiz quiz) { this.quiz = quiz; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getRespostasJson() { return respostasJson; }
    public void setRespostasJson(String respostasJson) { this.respostasJson = respostasJson; }
    public String getResultadoJson() { return resultadoJson; }
    public void setResultadoJson(String resultadoJson) { this.resultadoJson = resultadoJson; }
    public BigDecimal getPontuacao() { return pontuacao; }
    public void setPontuacao(BigDecimal pontuacao) { this.pontuacao = pontuacao; }
    public Integer getAcertos() { return acertos; }
    public void setAcertos(Integer acertos) { this.acertos = acertos; }
    public Integer getTotalPerguntas() { return totalPerguntas; }
    public void setTotalPerguntas(Integer totalPerguntas) { this.totalPerguntas = totalPerguntas; }
    public LocalDateTime getEnviadoEm() { return enviadoEm; }
}
