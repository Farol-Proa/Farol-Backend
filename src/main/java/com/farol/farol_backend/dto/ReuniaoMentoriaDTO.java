package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.ReuniaoMentoria;
import com.farol.farol_backend.model.StatusReuniaoMentoria;
import java.time.LocalDateTime;

public class ReuniaoMentoriaDTO {
    private Long id;
    private Long vinculoId;
    private String titulo;
    private String pauta;
    private LocalDateTime dataHora;
    private Integer duracaoMinutos;
    private String linkReuniao;
    private StatusReuniaoMentoria status;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;

    public ReuniaoMentoriaDTO() {
    }

    public ReuniaoMentoriaDTO(ReuniaoMentoria r) {
        this.id = r.getId();
        if (r.getVinculo() != null) {
            this.vinculoId = r.getVinculo().getId();
        }
        this.titulo = r.getTitulo();
        this.pauta = r.getPauta();
        this.dataHora = r.getDataHora();
        this.duracaoMinutos = r.getDuracaoMinutos();
        this.linkReuniao = r.getLinkReuniao();
        this.status = r.getStatus();
        this.criadoEm = r.getCriadoEm();
        this.atualizadoEm = r.getAtualizadoEm();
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

    public String getPauta() {
        return pauta;
    }

    public void setPauta(String pauta) {
        this.pauta = pauta;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public Integer getDuracaoMinutos() {
        return duracaoMinutos;
    }

    public void setDuracaoMinutos(Integer duracaoMinutos) {
        this.duracaoMinutos = duracaoMinutos;
    }

    public String getLinkReuniao() {
        return linkReuniao;
    }

    public void setLinkReuniao(String linkReuniao) {
        this.linkReuniao = linkReuniao;
    }

    public StatusReuniaoMentoria getStatus() {
        return status;
    }

    public void setStatus(StatusReuniaoMentoria status) {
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
