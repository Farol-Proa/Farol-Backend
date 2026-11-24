package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SolicitacaoMentoriaDTO {

    @NotNull(message = "O ID do mentor é obrigatório")
    private Long mentorId;

    @NotBlank(message = "O objetivo da mentoria é obrigatório")
    @Size(max = 1000, message = "O objetivo deve ter no máximo 1000 caracteres")
    private String objetivo;

    public Long getMentorId() {
        return mentorId;
    }

    public void setMentorId(Long mentorId) {
        this.mentorId = mentorId;
    }

    public String getObjetivo() {
        return objetivo;
    }

    public void setObjetivo(String objetivo) {
        this.objetivo = objetivo;
    }
}
