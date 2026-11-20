package com.farol.farol_backend.dto;

public class NotaCadastroDTO {
    private String texto;
    private Boolean concluida;

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public Boolean getConcluida() { return concluida; }
    public void setConcluida(Boolean concluida) { this.concluida = concluida; }
}