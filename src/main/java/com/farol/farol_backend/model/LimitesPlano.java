package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "limites_plano")
public class LimitesPlano {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plano_id", nullable = false, unique = true)
    private Plano plano;

    @Column(name = "max_objetivos")
    private Integer maxObjetivos;

    @Column(name = "max_etapas")
    private Integer maxEtapas;

    @Column(name = "max_tarefas")
    private Integer maxTarefas;

    @Column(name = "max_solicitacoes_ia_mes", nullable = false)
    private Integer maxSolicitacoesIaMes;

    @Column(name = "max_tokens_ia_mes", nullable = false)
    private Long maxTokensIaMes;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    public LimitesPlano() {}

    @PrePersist
    protected void onCreate() {
        if (criadoEm == null) {
            criadoEm = LocalDateTime.now();
        }
        if (atualizadoEm == null) {
            atualizadoEm = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Plano getPlano() {
        return plano;
    }

    public void setPlano(Plano plano) {
        this.plano = plano;
    }

    public Integer getMaxObjetivos() {
        return maxObjetivos;
    }

    public void setMaxObjetivos(Integer maxObjetivos) {
        this.maxObjetivos = maxObjetivos;
    }

    public Integer getMaxEtapas() {
        return maxEtapas;
    }

    public void setMaxEtapas(Integer maxEtapas) {
        this.maxEtapas = maxEtapas;
    }

    public Integer getMaxTarefas() {
        return maxTarefas;
    }

    public void setMaxTarefas(Integer maxTarefas) {
        this.maxTarefas = maxTarefas;
    }

    public Integer getMaxSolicitacoesIaMes() {
        return maxSolicitacoesIaMes;
    }

    public void setMaxSolicitacoesIaMes(Integer maxSolicitacoesIaMes) {
        this.maxSolicitacoesIaMes = maxSolicitacoesIaMes;
    }

    public Long getMaxTokensIaMes() {
        return maxTokensIaMes;
    }

    public void setMaxTokensIaMes(Long maxTokensIaMes) {
        this.maxTokensIaMes = maxTokensIaMes;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LimitesPlano that = (LimitesPlano) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "LimitesPlano{" +
                "id=" + id +
                ", maxObjetivos=" + maxObjetivos +
                ", maxEtapas=" + maxEtapas +
                ", maxTarefas=" + maxTarefas +
                ", maxSolicitacoesIaMes=" + maxSolicitacoesIaMes +
                ", maxTokensIaMes=" + maxTokensIaMes +
                '}';
    }
}
