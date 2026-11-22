package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import tools.jackson.databind.JsonNode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "notas")
public class Nota {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 200)
    private String titulo;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "conteudo_json", nullable = false, columnDefinition = "json")
    private JsonNode conteudo;

    @Column(name = "versao_conteudo", nullable = false)
    private Integer versaoConteudo = 1;

    // JPA advances this field on each update and detects concurrent stale writes.
    @Version
    @Column(nullable = false)
    private Long revisao = 0L;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "objetivo_id")
    private Objetivo objetivo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "etapa_id")
    private Etapa etapa;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;
    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @PrePersist void aoCriar() { criadoEm = atualizadoEm = LocalDateTime.now(java.time.Clock.systemUTC()); }
    @PreUpdate void aoAtualizar() { atualizadoEm = LocalDateTime.now(java.time.Clock.systemUTC()); }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public JsonNode getConteudo() { return conteudo; }
    public void setConteudo(JsonNode conteudo) { this.conteudo = conteudo; }
    public Integer getVersaoConteudo() { return versaoConteudo; }
    public Long getRevisao() { return revisao; }
    public Objetivo getObjetivo() { return objetivo; }
    public void setObjetivo(Objetivo objetivo) { this.objetivo = objetivo; }
    public Etapa getEtapa() { return etapa; }
    public void setEtapa(Etapa etapa) { this.etapa = etapa; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
}
