package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.Nota;

public class NotaRespostaDTO {
    private final Long id;
    private final String texto;
    private final boolean concluida;

    public NotaRespostaDTO(Nota nota) {
        this.id = nota.getId();
        this.texto = nota.getTexto();
        this.concluida = nota.isConcluida();
    }

    public Long getId() { return id; }
    public String getTexto() { return texto; }
    public boolean getConcluida() { return concluida; }
}