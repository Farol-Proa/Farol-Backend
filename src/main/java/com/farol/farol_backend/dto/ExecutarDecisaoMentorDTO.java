package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ExecutarDecisaoMentorDTO {

    @NotBlank(message = "O token de confirmação é obrigatório")
    private String token;

    @Size(max = 500, message = "O motivo da rejeição não pode exceder 500 caracteres")
    private String motivoRejeicao;

    public ExecutarDecisaoMentorDTO() {
    }

    public ExecutarDecisaoMentorDTO(String token, String motivoRejeicao) {
        this.token = token;
        this.motivoRejeicao = motivoRejeicao;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getMotivoRejeicao() {
        return motivoRejeicao;
    }

    public void setMotivoRejeicao(String motivoRejeicao) {
        this.motivoRejeicao = motivoRejeicao;
    }
}
