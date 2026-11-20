package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.Objetivo;
import java.time.LocalDate;
import java.util.List;

public class ObjetivoArvoreRespostaDTO {
    private final Long id;
    private final String titulo;
    private final String descricao;
    private final String prioridade;
    private final String status;
    private final LocalDate prazo;
    private final Integer ordem;
    private final List<EtapaArvoreRespostaDTO> etapas;

    public ObjetivoArvoreRespostaDTO(Objetivo objetivo, List<EtapaArvoreRespostaDTO> etapas) {
        this.id = objetivo.getId();
        this.titulo = objetivo.getTitulo();
        this.descricao = objetivo.getDescricao();
        this.prioridade = objetivo.getPrioridade().name();
        this.status = objetivo.getStatus().name();
        this.prazo = objetivo.getPrazo();
        this.ordem = objetivo.getOrdem();
        this.etapas = List.copyOf(etapas);
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public String getPrioridade() { return prioridade; }
    public String getStatus() { return status; }
    public LocalDate getPrazo() { return prazo; }
    public Integer getOrdem() { return ordem; }
    public List<EtapaArvoreRespostaDTO> getEtapas() { return etapas; }
}