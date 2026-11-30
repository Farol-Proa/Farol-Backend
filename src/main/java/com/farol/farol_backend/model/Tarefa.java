
package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import com.farol.farol_backend.model.OrigemCriacao;

@Entity
@Table(name = "tarefas")
public class Tarefa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "etapa_id", nullable = false)
    private Etapa etapa;

    @Column(nullable = false, length = 180)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(nullable = false)
    private Integer ordem;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Boolean obrigatoria = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem_criacao", nullable = false)
    private OrigemCriacao origemCriacao = OrigemCriacao.MANUAL;

    @Column
    private LocalDateTime prazo;

    @Column(name = "concluida_em")
    private LocalDateTime concluidaEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    public Tarefa() {
        this.ordem = 0;
        this.status = "NAO_INICIADA";
    }

    public Long getId() {
        return id;
    }

    public Etapa getEtapa() {
        return etapa;
    }

    public void setEtapa(Etapa etapa) {
        this.etapa = etapa;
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

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem;
    }

    public Boolean getConcluida() {
        return "CONCLUIDA".equals(status);
    }

    public void setConcluida(Boolean concluida) {
        if (Boolean.TRUE.equals(concluida)) {
            this.status = "CONCLUIDA";
            // Uma nova requisição com o mesmo estado preserva a data original.
            if (this.concluidaEm == null) {
                this.concluidaEm = LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo"));
            }
        } else {
            this.status = "NAO_INICIADA";
            this.concluidaEm = null;
        }
    }

    public LocalDateTime getConcluidaEm() {
        return concluidaEm;
    }

    public void setConcluidaEm(LocalDateTime concluidaEm) {
        this.concluidaEm = concluidaEm;
    }

    public Boolean getObrigatoria() { return obrigatoria; }
    public void setObrigatoria(Boolean obrigatoria) { this.obrigatoria = obrigatoria; }
    public OrigemCriacao getOrigemCriacao() { return origemCriacao; }
    public void setOrigemCriacao(OrigemCriacao origemCriacao) { this.origemCriacao = origemCriacao; }
    public LocalDateTime getPrazo() { return prazo; }
    public void setPrazo(LocalDateTime prazo) { this.prazo = prazo; }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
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
