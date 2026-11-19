package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;

public class TokenRequestDTO {
    @NotBlank
    private String token;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
}
