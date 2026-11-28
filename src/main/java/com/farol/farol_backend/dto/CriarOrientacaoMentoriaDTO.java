package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class CriarOrientacaoMentoriaDTO {

    @NotBlank(message = "O título da orientação é obrigatório")
    @Size(max = 180, message = "O título deve ter no máximo 180 caracteres")
    private String titulo;

    @NotBlank(message = "O conteúdo da orientação é obrigatório")
    @Size(max = 10000, message = "O conteúdo deve ter no máximo 10000 caracteres")
    private String conteudo;

    @Size(max = 5000, message = "As recomendações devem ter no máximo 5000 caracteres")
    private String recomendacoes;

    private Long objetivoId;

    private LocalDate prazo;

    public CriarOrientacaoMentoriaDTO() {
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getConteudo() {
        return conteudo;
    }

    public void setConteudo(String conteudo) {
        this.conteudo = conteudo;
    }

    public String getRecomendacoes() {
        return recomendacoes;
    }

    public void setRecomendacoes(String recomendacoes) {
        this.recomendacoes = recomendacoes;
    }

    public Long getObjetivoId() {
        return objetivoId;
    }

    public void setObjetivoId(Long objetivoId) {
        this.objetivoId = objetivoId;
    }

    public LocalDate getPrazo() {
        return prazo;
    }

    public void setPrazo(LocalDate prazo) {
        this.prazo = prazo;
    }
}
