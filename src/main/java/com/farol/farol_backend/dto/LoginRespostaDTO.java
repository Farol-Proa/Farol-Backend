package com.farol.farol_backend.dto;

public class LoginRespostaDTO {

    private UsuarioRespostaDTO usuario;
    private String token;

    public LoginRespostaDTO(UsuarioRespostaDTO usuario, String token) {
        this.usuario = usuario;
        this.token = token;
    }

    public UsuarioRespostaDTO getUsuario() {
        return usuario;
    }

    public String getToken() {
        return token;
    }
}