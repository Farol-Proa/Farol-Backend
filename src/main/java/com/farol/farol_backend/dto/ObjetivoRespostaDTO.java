package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.Objetivo;
import java.time.LocalDate;

public class ObjetivoRespostaDTO {

    private Long id;
    private String titulo;
    private String descricao;
    private String prioridade;
    private String status;
    private LocalDate prazo;
    private Integer ordem;

    public ObjetivoRespostaDTO(Objetivo objetivo) {
        this.id = objetivo.getId();
        this.titulo = objetivo.getTitulo();
        this.descricao = objetivo.getDescricao();
        this.prioridade = objetivo.getPrioridade().name();
        this.status = objetivo.getStatus().name();
        this.prazo = objetivo.getPrazo();
        this.ordem = objetivo.getOrdem();
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getPrioridade() {
        return prioridade;
    }

    public String getStatus() {
        return status;
    }

    public LocalDate getPrazo() {
        return prazo;
    }

    public Integer getOrdem() {
        return ordem;
    }
}