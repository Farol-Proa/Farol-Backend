package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.OrientacaoMentoria;
import com.farol.farol_backend.model.StatusOrientacaoMentoria;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class OrientacaoMentoriaDTO {
    private Long id;
    private Long vinculoId;
    private String titulo;
    private String conteudo;
    private String recomendacoes;
    private Long objetivoId;
    private String objetivoTitulo;
    private LocalDate prazo;
    private StatusOrientacaoMentoria status;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;

    public OrientacaoMentoriaDTO() {
    }

    public OrientacaoMentoriaDTO(OrientacaoMentoria o) {
        this.id = o.getId();
        if (o.getVinculo() != null) {
            this.vinculoId = o.getVinculo().getId();
        }
        this.titulo = o.getTitulo();
        this.conteudo = o.getConteudo();
        this.recomendacoes = o.getRecomendacoes();
        if (o.getObjetivo() != null) {
            this.objetivoId = o.getObjetivo().getId();
            this.objetivoTitulo = o.getObjetivo().getTitulo();
        }
        this.prazo = o.getPrazo();
        this.status = o.getStatus();
        this.criadoEm = o.getCriadoEm();
        this.atualizadoEm = o.getAtualizadoEm();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVinculoId() {
        return vinculoId;
    }

    public void setVinculoId(Long vinculoId) {
        this.vinculoId = vinculoId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getConteudo() {
        return conteudo;
    }

    public void setConteudo(String conteudo) {
        this.conteudo = conteudo;
    }

    public String getRecomendacoes() {
        return recomendacoes;
    }

    public void setRecomendacoes(String recomendacoes) {
        this.recomendacoes = recomendacoes;
    }

    public Long getObjetivoId() {
        return objetivoId;
    }

    public void setObjetivoId(Long objetivoId) {
        this.objetivoId = objetivoId;
    }

    public String getObjetivoTitulo() {
        return objetivoTitulo;
    }

    public void setObjetivoTitulo(String objetivoTitulo) {
        this.objetivoTitulo = objetivoTitulo;
    }

    public LocalDate getPrazo() {
        return prazo;
    }

    public void setPrazo(LocalDate prazo) {
        this.prazo = prazo;
    }

    public StatusOrientacaoMentoria getStatus() {
        return status;
    }

    public void setStatus(StatusOrientacaoMentoria status) {
        this.status = status;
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
}
