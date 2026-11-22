package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "conexoes_etapas")
public class ConexaoEtapas {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "objetivo_id", nullable = false)
    private Objetivo objetivo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origem_etapa_id", nullable = false)
    private Etapa origem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destino_etapa_id", nullable = false)
    private Etapa destino;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected ConexaoEtapas() {}

    public ConexaoEtapas(Objetivo objetivo, Etapa origem, Etapa destino) {
        this.objetivo = objetivo;
        this.origem = origem;
        this.destino = destino;
    }

    public Long getId() { return id; }
    public Objetivo getObjetivo() { return objetivo; }
    public Etapa getOrigem() { return origem; }
    public Etapa getDestino() { return destino; }
    public LocalDateTime getCriadoEm() { return criadoEm; }

    @PrePersist
    void aoCriar() { criadoEm = LocalDateTime.now(); }
}
