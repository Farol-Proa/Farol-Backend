
package com.farol.farol_backend.dto;

import java.time.LocalDateTime;

public class TarefaRespostaDTO {

    private Long id;
    private Long etapaId;
    private String titulo;
    private String descricao;
    private Integer ordem;
    private Boolean concluida;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;
    private Boolean obrigatoria;
    private LocalDateTime prazo;
    private String origemCriacao;

    public TarefaRespostaDTO(
            Long id,
            Long etapaId,
            String titulo,
            String descricao,
            Integer ordem,
            Boolean concluida,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm
            , Boolean obrigatoria, LocalDateTime prazo, String origemCriacao
    ) {
        this.id = id;
        this.etapaId = etapaId;
        this.titulo = titulo;
        this.descricao = descricao;
        this.ordem = ordem;
        this.concluida = concluida;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
        this.obrigatoria = obrigatoria;
        this.prazo = prazo;
        this.origemCriacao = origemCriacao;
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

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
    public Boolean getObrigatoria() { return obrigatoria; }
    public LocalDateTime getPrazo() { return prazo; }
    public String getOrigemCriacao() { return origemCriacao; }
}
