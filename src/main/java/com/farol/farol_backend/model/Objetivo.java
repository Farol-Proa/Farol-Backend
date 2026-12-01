package com.farol.farol_backend.model;

import jakarta.persistence.*;
import org.hibernate.annotations.DynamicUpdate;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@DynamicUpdate
@Table(name = "objetivos")
public class Objetivo {

    public Objetivo() {
        this.prioridade = PrioridadeObjetivo.MEDIA;
        this.status = StatusObjetivo.NAO_INICIADO;
        this.origemCriacao = OrigemCriacao.MANUAL;
        this.ordem = 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PrioridadeObjetivo prioridade;

    @Column
    private LocalDate prazo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusObjetivo status;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem_criacao", nullable = false, length = 10)
    private OrigemCriacao origemCriacao;

    @Column(nullable = false)
    private Integer ordem;

    @Column(name = "destino_final_x", nullable = false)
    private double destinoFinalX = 344;

    @Column(name = "destino_final_y", nullable = false)
    private double destinoFinalY;

    @Column(name = "destino_final_etapa_id")
    private Long destinoFinalEtapaId;

    public double getDestinoFinalX() {
        return destinoFinalX;
    }

    public double getDestinoFinalY() {
        return destinoFinalY;
    }

    public void posicionarDestinoFinal(double x, double y) {
        destinoFinalX = x;
        destinoFinalY = y;
    }

    public Long getDestinoFinalEtapaId() {
        return destinoFinalEtapaId;
    }

    public void setDestinoFinalEtapaId(Long etapaId) {
        destinoFinalEtapaId = etapaId;
    }

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @OneToMany(
            mappedBy = "objetivo",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<Etapa> etapas = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public PrioridadeObjetivo getPrioridade() {
        return prioridade;
    }

    public void setPrioridade(PrioridadeObjetivo prioridade) {
        this.prioridade = prioridade;
    }

    public LocalDate getPrazo() {
        return prazo;
    }

    public void setPrazo(LocalDate prazo) {
        this.prazo = prazo;
    }

    public StatusObjetivo getStatus() {
        return status;
    }

    public void setStatus(StatusObjetivo status) {
        this.status = status;
    }

    public OrigemCriacao getOrigemCriacao() {
        return origemCriacao;
    }

    public void setOrigemCriacao(OrigemCriacao origemCriacao) {
        this.origemCriacao = origemCriacao;
    }

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(LocalDateTime atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    @PrePersist
    protected void aoCriar() {
        LocalDateTime agora = LocalDateTime.now();

        criadoEm = agora;
        atualizadoEm = agora;
    }

    @PreUpdate
    protected void aoAtualizar() {
        atualizadoEm = LocalDateTime.now();
    }
}
