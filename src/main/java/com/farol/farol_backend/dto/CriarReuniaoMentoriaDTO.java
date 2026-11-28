package com.farol.farol_backend.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public class CriarReuniaoMentoriaDTO {

    @NotBlank(message = "O título da reunião é obrigatório")
    @Size(max = 180, message = "O título deve ter no máximo 180 caracteres")
    private String titulo;

    @Size(max = 2000, message = "A pauta deve ter no máximo 2000 caracteres")
    private String pauta;

    @NotNull(message = "A data e hora da reunião são obrigatórias")
    private LocalDateTime dataHora;

    private Integer duracaoMinutos = 60;

    @Size(max = 500, message = "O link deve ter no máximo 500 caracteres")
    private String linkReuniao;

    public CriarReuniaoMentoriaDTO() {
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
}
