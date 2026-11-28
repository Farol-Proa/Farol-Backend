package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EnviarMensagemMentoriaDTO {

    @NotBlank(message = "O conteúdo da mensagem é obrigatório")
    @Size(max = 4000, message = "A mensagem pode ter no máximo 4000 caracteres")
    private String conteudo;

    public EnviarMensagemMentoriaDTO() {
    }

    public EnviarMensagemMentoriaDTO(String conteudo) {
        this.conteudo = conteudo;
    }

    public String getConteudo() {
        return conteudo;
    }

    public void setConteudo(String conteudo) {
        this.conteudo = conteudo;
    }
}
