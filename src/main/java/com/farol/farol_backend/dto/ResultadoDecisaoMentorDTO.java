package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.StatusMentor;

public class ResultadoDecisaoMentorDTO {

    private boolean sucesso;
    private String mensagem;
    private StatusMentor status;

    public ResultadoDecisaoMentorDTO() {
    }

    public ResultadoDecisaoMentorDTO(boolean sucesso, String mensagem, StatusMentor status) {
        this.sucesso = sucesso;
        this.mensagem = mensagem;
        this.status = status;
    }

    public boolean isSucesso() {
        return sucesso;
    }

    public void setSucesso(boolean sucesso) {
        this.sucesso = sucesso;
    }

    public String getMensagem() {
        return mensagem;
    }

    public void setMensagem(String mensagem) {
        this.mensagem = mensagem;
    }

    public StatusMentor getStatus() {
        return status;
    }

    public void setStatus(StatusMentor status) {
        this.status = status;
    }
}
