package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.StatusReuniaoMentoria;
import jakarta.validation.constraints.NotNull;

public class AtualizarStatusReuniaoDTO {

    @NotNull(message = "O status da reunião é obrigatório")
    private StatusReuniaoMentoria status;

    public AtualizarStatusReuniaoDTO() {
    }

    public AtualizarStatusReuniaoDTO(StatusReuniaoMentoria status) {
        this.status = status;
    }

    public StatusReuniaoMentoria getStatus() {
        return status;
    }

    public void setStatus(StatusReuniaoMentoria status) {
        this.status = status;
    }
}
