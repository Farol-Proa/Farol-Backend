package com.farol.farol_backend.dto;

import java.time.LocalDate;

public class TarefaPrazoDTO {
    private LocalDate prazo;

    public LocalDate getPrazo() {
        return prazo;
    }

    public void setPrazo(LocalDate prazo) {
        this.prazo = prazo;
    }
}