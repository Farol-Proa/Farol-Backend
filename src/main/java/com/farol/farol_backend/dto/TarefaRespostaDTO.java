
package com.farol.farol_backend.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class TarefaRespostaDTO {

    private Long id;
    private Long etapaId;
    private String titulo;
    private String descricao;
    private Integer ordem;
    private Boolean concluida;
    private LocalDate prazo;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;

    public TarefaRespostaDTO(
            Long id,
            Long etapaId,
            String titulo,
            String descricao,
            Integer ordem,
            Boolean concluida,
            LocalDate prazo,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm
    ) {
        this.id = id;
        this.etapaId = etapaId;
        this.titulo = titulo;
        this.descricao = descricao;
        this.ordem = ordem;
        this.concluida = concluida;
        this.prazo = prazo;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
    }

    public Long getId() {
        return id;
    }

    public Long getEtapaId() {
        return etapaId;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public Integer getOrdem() {
        return ordem;
    }

    public Boolean getConcluida() {
        return concluida;
    }

    public LocalDate getPrazo() {
        return prazo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
