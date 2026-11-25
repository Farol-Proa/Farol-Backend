package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tokens_aprovacao_mentor")
public class TokenAprovacaoMentor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mentor_id", nullable = false)
    private PerfilMentor mentor;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false, length = 20)
    private String acao; // "APROVAR" ou "REJEITAR"

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    @Column(name = "usado_em")
    private LocalDateTime usadoEm;

    @Column(name = "origem_decisao", length = 50)
    private String origemDecisao = "EMAIL";

    public TokenAprovacaoMentor() {
    }

    public TokenAprovacaoMentor(PerfilMentor mentor, String tokenHash, String acao,
                                LocalDateTime criadoEm, LocalDateTime expiraEm) {
        this.mentor = mentor;
        this.tokenHash = tokenHash;
        this.acao = acao;
        this.criadoEm = criadoEm;
        this.expiraEm = expiraEm;
        this.origemDecisao = "EMAIL";
    }

    @PrePersist
    void aoCriar() {
        if (this.criadoEm == null) {
            this.criadoEm = LocalDateTime.now();
        }
        if (this.origemDecisao == null) {
            this.origemDecisao = "EMAIL";
        }
    }

    public boolean isExpirado() {
        return LocalDateTime.now().isAfter(this.expiraEm);
    }

    public boolean isUsado() {
        return this.usadoEm != null;
    }

    public boolean isValido() {
        return !isUsado() && !isExpirado();
    }

    public Long getId() {
        return id;
    }

    public PerfilMentor getMentor() {
        return mentor;
    }

    public void setMentor(PerfilMentor mentor) {
        this.mentor = mentor;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public String getAcao() {
        return acao;
    }

    public void setAcao(String acao) {
        this.acao = acao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getExpiraEm() {
        return expiraEm;
    }

    public void setExpiraEm(LocalDateTime expiraEm) {
        this.expiraEm = expiraEm;
    }

    public LocalDateTime getUsadoEm() {
        return usadoEm;
    }

    public void setUsadoEm(LocalDateTime usadoEm) {
        this.usadoEm = usadoEm;
    }

    public String getOrigemDecisao() {
        return origemDecisao;
    }

    public void setOrigemDecisao(String origemDecisao) {
        this.origemDecisao = origemDecisao;
    }
}
