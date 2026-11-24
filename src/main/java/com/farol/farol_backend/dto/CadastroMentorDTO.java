package com.farol.farol_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public class CadastroMentorDTO {

    // Dados de acesso (utilizados caso o usuário ainda não possua conta)
    private String nome;
    private String email;
    private String senha;
    private LocalDate dataNascimento;

    // Perfil profissional
    @NotBlank(message = "O link do LinkedIn é obrigatório")
    private String linkedin;

    @NotBlank(message = "O cargo é obrigatório")
    @Size(max = 150, message = "O cargo deve ter no máximo 150 caracteres")
    private String cargo;

    @NotBlank(message = "A área de atuação é obrigatória")
    @Size(max = 100, message = "A área deve ter no máximo 100 caracteres")
    private String area;

    private List<String> habilidades;

    @NotBlank(message = "A biografia é obrigatória")
    @Size(max = 250, message = "A biografia deve ter no máximo 250 caracteres")
    private String bio;

    private List<String> disponibilidade;

    @NotBlank(message = "O link de reunião padrão é obrigatório")
    private String linkReuniaoPadrao;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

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
