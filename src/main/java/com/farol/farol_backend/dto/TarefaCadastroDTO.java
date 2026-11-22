
package com.farol.farol_backend.dto;

import java.time.LocalDateTime;

public class TarefaCadastroDTO {

    private String titulo;
    private String descricao;
    private Integer ordem;
    private Boolean obrigatoria;
    private LocalDateTime prazo;

    public TarefaCadastroDTO() {
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem;
    }

    public Boolean getObrigatoria() { return obrigatoria; }
    public void setObrigatoria(Boolean obrigatoria) { this.obrigatoria = obrigatoria; }
    public LocalDateTime getPrazo() { return prazo; }
    public void setPrazo(LocalDateTime prazo) { this.prazo = prazo; }
}
