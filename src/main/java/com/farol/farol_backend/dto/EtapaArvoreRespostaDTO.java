package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.StatusEtapa;
import java.time.LocalDate;
import java.util.List;

public class EtapaArvoreRespostaDTO {
    private final Long id;
    private final Long objetivoId;
    private final String titulo;
    private final String descricao;
    private final Integer ordem;
    private final StatusEtapa status;
    private final LocalDate prazo;
    private final List<TarefaArvoreRespostaDTO> tarefas;

    public EtapaArvoreRespostaDTO(Etapa etapa, List<TarefaArvoreRespostaDTO> tarefas) {
        this.id = etapa.getId();
        this.objetivoId = etapa.getObjetivo().getId();
        this.titulo = etapa.getTitulo();
        this.descricao = etapa.getDescricao();
        this.ordem = etapa.getOrdem();
        this.status = etapa.getStatus();
        this.prazo = etapa.getPrazo();
        this.tarefas = List.copyOf(tarefas);
    }

    public Long getId() { return id; }
    public Long getObjetivoId() { return objetivoId; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public Integer getOrdem() { return ordem; }
    public StatusEtapa getStatus() { return status; }
    public LocalDate getPrazo() { return prazo; }
    public List<TarefaArvoreRespostaDTO> getTarefas() { return tarefas; }
}