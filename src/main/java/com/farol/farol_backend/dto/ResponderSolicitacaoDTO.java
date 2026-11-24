package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotNull;

public class ResponderSolicitacaoDTO {

    @NotNull(message = "A decisão de aceitar ou recusar é obrigatória")
    private Boolean aceitar;

    // Obrigatório caso aceitar seja true
    private String linkReuniao;

    public Boolean getAceitar() {
        return aceitar;
    }

    public void setAceitar(Boolean aceitar) {
        this.aceitar = aceitar;
    }

    public String getLinkReuniao() {
        return linkReuniao;
    }

    public void setLinkReuniao(String linkReuniao) {
        this.linkReuniao = linkReuniao;
    }
}
