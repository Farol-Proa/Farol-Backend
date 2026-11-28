package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "quizzes")
public class Quiz {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etapa_id", nullable = false, unique = true)
    private Etapa etapa;

    @Column(nullable = false, length = 180)
    private String titulo;
    @Column(columnDefinition = "TEXT")
    private String descricao;
    @Column(name = "perguntas_json", nullable = false, columnDefinition = "json")
    private String perguntasJson;
    @Column(name = "gabarito_json", nullable = false, columnDefinition = "json")
    private String gabaritoJson;
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;
    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @PrePersist void aoCriar() { criadoEm = atualizadoEm = LocalDateTime.now(java.time.Clock.systemUTC()); }
    @PreUpdate void aoAtualizar() { atualizadoEm = LocalDateTime.now(java.time.Clock.systemUTC()); }
    public Long getId() { return id; }
    public Etapa getEtapa() { return etapa; }
    public void setEtapa(Etapa etapa) { this.etapa = etapa; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getPerguntasJson() { return perguntasJson; }
    public void setPerguntasJson(String perguntasJson) { this.perguntasJson = perguntasJson; }
    public String getGabaritoJson() { return gabaritoJson; }
    public void setGabaritoJson(String gabaritoJson) { this.gabaritoJson = gabaritoJson; }
}
