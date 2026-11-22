
package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.StatusEtapa;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class EtapaRespostaDTO {

    private Long id;
    private Long objetivoId;
    private String titulo;
    private String descricao;
    private Integer ordem;
    private StatusEtapa status;
    private LocalDate prazo;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;
    private Double posicaoX;
    private Double posicaoY;
    private String conteudo;

    public EtapaRespostaDTO(
            Long id,
            Long objetivoId,
            String titulo,
            String descricao,
            Integer ordem,
            StatusEtapa status,
            LocalDate prazo,
            LocalDateTime criadoEm,
            LocalDateTime atualizadoEm,
            Double posicaoX, Double posicaoY, String conteudo
    ) {
        this.id = id;
        this.objetivoId = objetivoId;
        this.titulo = titulo;
        this.descricao = descricao;
        this.ordem = ordem;
        this.status = status;
        this.prazo = prazo;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
        this.posicaoX=posicaoX; this.posicaoY=posicaoY; this.conteudo=conteudo;
    }

    public Long getId() {
        return id;
    }

    public Long getObjetivoId() {
        return objetivoId;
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

    public StatusEtapa getStatus() {
        return status;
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
    public Double getPosicaoX(){return posicaoX;} public Double getPosicaoY(){return posicaoY;} public String getConteudo(){return conteudo;}
}
