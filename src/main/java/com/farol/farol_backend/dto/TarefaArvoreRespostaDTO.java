package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.Tarefa;
import java.time.LocalDate;

public class TarefaArvoreRespostaDTO {
    private final Long id;
    private final Long etapaId;
    private final String titulo;
    private final String descricao;
    private final Integer ordem;
    private final String status;
    private final Boolean concluida;
    private final LocalDate prazo;

    public TarefaArvoreRespostaDTO(Tarefa tarefa) {
        this.id = tarefa.getId();
        this.etapaId = tarefa.getEtapa().getId();
        this.titulo = tarefa.getTitulo();
        this.descricao = tarefa.getDescricao();
        this.ordem = tarefa.getOrdem();
        this.status = tarefa.getStatus();
        this.concluida = tarefa.getConcluida();
        this.prazo = tarefa.getPrazo();
    }

    public Long getId() { return id; }
    public Long getEtapaId() { return etapaId; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public Integer getOrdem() { return ordem; }
    public String getStatus() { return status; }
    public Boolean getConcluida() { return concluida; }
    public LocalDate getPrazo() { return prazo; }
}