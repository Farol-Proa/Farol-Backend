package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.StatusMentor;
import jakarta.validation.constraints.NotNull;

public class AtualizarStatusMentorDTO {

    @NotNull(message = "O status do mentor é obrigatório")
    private StatusMentor status;

    private String motivoRejeicao;

    public StatusMentor getStatus() {
        return status;
    }

    public void setStatus(StatusMentor status) {
        this.status = status;
    }

    public String getMotivoRejeicao() {
        return motivoRejeicao;
    }

    public void setMotivoRejeicao(String motivoRejeicao) {
        this.motivoRejeicao = motivoRejeicao;
    }
}
