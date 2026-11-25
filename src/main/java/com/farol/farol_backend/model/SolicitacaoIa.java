package com.farol.farol_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "solicitacoes_ia", indexes = {
        @Index(name = "idx_solicitacoes_usuario_data", columnList = "usuario_id, solicitada_em")
})
public class SolicitacaoIa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modelo_id", nullable = false)
    private ModeloIa modelo;

    @Column(name = "tipo_operacao", length = 80, nullable = false)
    private String tipoOperacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusSolicitacaoIa status;

    @Column(name = "entrada", columnDefinition = "LONGTEXT", nullable = false)
    private String entrada;

    @Column(name = "resposta", columnDefinition = "LONGTEXT")
    private String resposta;

    @Column(name = "versao_prompt", length = 40)
    private String versaoPrompt;

    @Column(name = "tokens_entrada", nullable = false)
    private int tokensEntrada = 0;

    @Column(name = "tokens_saida", nullable = false)
    private int tokensSaida = 0;

    @Column(name = "solicitada_em", nullable = false, updatable = false)
    private LocalDateTime solicitadaEm = LocalDateTime.now();

    @Column(name = "concluida_em")
    private LocalDateTime concluidaEm;

    public SolicitacaoIa() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public ModeloIa getModelo() {
        return modelo;
    }

    public void setModelo(ModeloIa modelo) {
        this.modelo = modelo;
    }

    public String getTipoOperacao() {
        return tipoOperacao;
    }

    public void setTipoOperacao(String tipoOperacao) {
        this.tipoOperacao = tipoOperacao;
    }

    public StatusSolicitacaoIa getStatus() {
        return status;
    }

    public void setStatus(StatusSolicitacaoIa status) {
        this.status = status;
    }

    public String getEntrada() {
        return entrada;
    }

    public void setEntrada(String entrada) {
        this.entrada = entrada;
    }

    public String getResposta() {
        return resposta;
    }

    public void setResposta(String resposta) {
        this.resposta = resposta;
    }

    public String getVersaoPrompt() {
        return versaoPrompt;
    }

    public void setVersaoPrompt(String versaoPrompt) {
        this.versaoPrompt = versaoPrompt;
    }

    public int getTokensEntrada() {
        return tokensEntrada;
    }

    public void setTokensEntrada(int tokensEntrada) {
        this.tokensEntrada = tokensEntrada;
    }

    public int getTokensSaida() {
        return tokensSaida;
    }

    public void setTokensSaida(int tokensSaida) {
        this.tokensSaida = tokensSaida;
    }

    public LocalDateTime getSolicitadaEm() {
        return solicitadaEm;
    }

    public void setSolicitadaEm(LocalDateTime solicitadaEm) {
        this.solicitadaEm = solicitadaEm;
    }

    public LocalDateTime getConcluidaEm() {
        return concluidaEm;
    }

    public void setConcluidaEm(LocalDateTime concluidaEm) {
        this.concluidaEm = concluidaEm;
    }

    public int getTotalTokens() {
        return tokensEntrada + tokensSaida;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SolicitacaoIa that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "SolicitacaoIa{" +
                "id=" + id +
                ", tipoOperacao='" + tipoOperacao + '\'' +
                ", status=" + status +
                ", tokensEntrada=" + tokensEntrada +
                ", tokensSaida=" + tokensSaida +
                ", solicitadaEm=" + solicitadaEm +
                '}';
    }
}
