package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitacoes_mentoria")
public class SolicitacaoMentoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentorado_id", nullable = false)
    private Usuario mentorado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentor_id", nullable = false)
    private PerfilMentor mentor;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String objetivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusSolicitacaoMentoria status = StatusSolicitacaoMentoria.PENDENTE;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "respondido_em")
    private LocalDateTime respondidoEm;

    public SolicitacaoMentoria() {
    }

    @PrePersist
    void aoCriar() {
        this.criadoEm = LocalDateTime.now();
        if (this.status == null) {
            this.status = StatusSolicitacaoMentoria.PENDENTE;
        }
    }

    public Long getId() {
        return id;
    }

    public Usuario getMentorado() {
        return mentorado;
    }

    public void setMentorado(Usuario mentorado) {
        this.mentorado = mentorado;
    }

    public PerfilMentor getMentor() {
        return mentor;
    }

    public void setMentor(PerfilMentor mentor) {
        this.mentor = mentor;
    }

    public String getObjetivo() {
        return objetivo;
    }

    public void setObjetivo(String objetivo) {
        this.objetivo = objetivo;
    }

    public StatusSolicitacaoMentoria getStatus() {
        return status;
    }

    public void setStatus(StatusSolicitacaoMentoria status) {
        this.status = status;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getRespondidoEm() {
        return respondidoEm;
    }

    public void setRespondidoEm(LocalDateTime respondidoEm) {
        this.respondidoEm = respondidoEm;
    }
}
