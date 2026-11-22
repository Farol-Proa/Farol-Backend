package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResetPasswordDTO {
    @NotBlank
    private String token;

    @NotBlank
    @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
    private String senha;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
}
