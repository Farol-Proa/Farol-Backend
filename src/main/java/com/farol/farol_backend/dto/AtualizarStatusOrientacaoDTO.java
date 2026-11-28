package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.StatusOrientacaoMentoria;
import jakarta.validation.constraints.NotNull;

public class AtualizarStatusOrientacaoDTO {

    @NotNull(message = "O status da orientação é obrigatório")
    private StatusOrientacaoMentoria status;

    public AtualizarStatusOrientacaoDTO() {
    }

    public AtualizarStatusOrientacaoDTO(StatusOrientacaoMentoria status) {
        this.status = status;
    }

    public StatusOrientacaoMentoria getStatus() {
        return status;
    }

    public void setStatus(StatusOrientacaoMentoria status) {
        this.status = status;
    }
}
