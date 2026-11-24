package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;

public class AtualizarLinkReuniaoDTO {

    @NotBlank(message = "O link da reunião é obrigatório")
    private String linkReuniao;

    public String getLinkReuniao() {
        return linkReuniao;
    }

    public void setLinkReuniao(String linkReuniao) {
        this.linkReuniao = linkReuniao;
    }
}
