package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public class CadastroMentorDTO {

    @NotBlank(message = "O link do LinkedIn é obrigatório")
    @Size(max = 255)
    private String linkedin;

    @NotBlank(message = "O cargo é obrigatório")
    @Size(max = 150, message = "O cargo deve ter no máximo 150 caracteres")
    private String cargo;

    @NotBlank(message = "A área de atuação é obrigatória")
    @Size(max = 100, message = "A área deve ter no máximo 100 caracteres")
    private String area;

    @Size(max = 20)
    private List<@NotBlank @Size(max = 60) String> habilidades;

    @NotBlank(message = "A biografia é obrigatória")
    @Size(max = 250, message = "A biografia deve ter no máximo 250 caracteres")
    private String bio;

    @NotEmpty(message = "Selecione pelo menos um turno de disponibilidade")
    @Size(max = 3)
    private List<@NotBlank @Size(max = 30) String> disponibilidade;

    @NotBlank(message = "O link de reunião padrão é obrigatório")
    @Size(max = 500)
    private String linkReuniaoPadrao;

    public String getLinkedin() {
        return linkedin;
    }

    public void setLinkedin(String linkedin) {
        this.linkedin = linkedin;
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public List<String> getHabilidades() {
        return habilidades;
    }

    public void setHabilidades(List<String> habilidades) {
        this.habilidades = habilidades;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public List<String> getDisponibilidade() {
        return disponibilidade;
    }

    public void setDisponibilidade(List<String> disponibilidade) {
        this.disponibilidade = disponibilidade;
    }

    public String getLinkReuniaoPadrao() {
        return linkReuniaoPadrao;
    }

    public void setLinkReuniaoPadrao(String linkReuniaoPadrao) {
        this.linkReuniaoPadrao = linkReuniaoPadrao;
    }
}
