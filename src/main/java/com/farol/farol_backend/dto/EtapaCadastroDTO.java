
package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.StatusEtapa;
import java.time.LocalDate;

public class EtapaCadastroDTO {

    private String titulo;
    private String descricao;
    private Integer ordem;
    private StatusEtapa status;
    private LocalDate prazo;

    public EtapaCadastroDTO() {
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

    public StatusEtapa getStatus() {
        return status;
    }

    public void setStatus(StatusEtapa status) {
        this.status = status;
    }

    public LocalDate getPrazo() {
        return prazo;
    }

    public void setPrazo(LocalDate prazo) {
        this.prazo = prazo;
    }
}
