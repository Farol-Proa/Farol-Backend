package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "vinculos_mentoria")
public class VinculoMentoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentorado_id", nullable = false)
    private Usuario mentorado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentor_id", nullable = false)
    private PerfilMentor mentor;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitacao_id", nullable = false, unique = true)
    private SolicitacaoMentoria solicitacao;

    @Column(name = "link_reuniao", nullable = false, length = 500)
    private String linkReuniao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusVinculoMentoria status = StatusVinculoMentoria.ATIVO;

    @Column(name = "iniciado_em", nullable = false, updatable = false)
    private LocalDateTime iniciadoEm;

    @Column(name = "encerrado_em")
    private LocalDateTime encerradoEm;

    public VinculoMentoria() {
    }

    @PrePersist
    void aoCriar() {
        this.iniciadoEm = LocalDateTime.now();
        if (this.status == null) {
            this.status = StatusVinculoMentoria.ATIVO;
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

    public SolicitacaoMentoria getSolicitacao() {
        return solicitacao;
    }

    public void setSolicitacao(SolicitacaoMentoria solicitacao) {
        this.solicitacao = solicitacao;
    }

    public String getLinkReuniao() {
        return linkReuniao;
    }

    public void setLinkReuniao(String linkReuniao) {
        this.linkReuniao = linkReuniao;
    }

    public StatusVinculoMentoria getStatus() {
        return status;
    }

    public void setStatus(StatusVinculoMentoria status) {
        this.status = status;
    }

    public LocalDateTime getIniciadoEm() {
        return iniciadoEm;
    }

    public LocalDateTime getEncerradoEm() {
        return encerradoEm;
    }

    public void setEncerradoEm(LocalDateTime encerradoEm) {
        this.encerradoEm = encerradoEm;
    }
}
