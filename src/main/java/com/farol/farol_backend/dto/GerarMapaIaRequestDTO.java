package com.farol.farol_backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class GerarMapaIaRequestDTO {

    @NotBlank(message = "O objetivo de aprendizagem é obrigatório.")
    @Size(min = 3, max = 180, message = "O objetivo deve ter entre 3 e 180 caracteres.")
    private String titulo;

    @Size(max = 50, message = "O nível de conhecimento deve ter até 50 caracteres.")
    private String nivelConhecimento;

    @Size(max = 1000, message = "Os conhecimentos prévios devem ter até 1000 caracteres.")
    private String conhecimentosPrevios;

    @Min(value = 1, message = "A disponibilidade mínima é de 1 hora por semana.")
    @Max(value = 168, message = "A disponibilidade não pode ultrapassar 168 horas por semana.")
    private Integer disponibilidadeSemanalHoras;

    @Min(value = 1, message = "O prazo mínimo é de 1 semana.")
    @Max(value = 104, message = "O prazo máximo é de 104 semanas.")
    private Integer prazoSemanas;

    @Size(max = 1000, message = "As preferências devem ter até 1000 caracteres.")
    private String preferencias;

    private boolean gerarQuizzes;

    public GerarMapaIaRequestDTO() {}

    public GerarMapaIaRequestDTO(String titulo, String nivelConhecimento, String conhecimentosPrevios,
                                 Integer disponibilidadeSemanalHoras, Integer prazoSemanas, String preferencias) {
        this.titulo = titulo;
        this.nivelConhecimento = nivelConhecimento;
        this.conhecimentosPrevios = conhecimentosPrevios;
        this.disponibilidadeSemanalHoras = disponibilidadeSemanalHoras;
        this.prazoSemanas = prazoSemanas;
        this.preferencias = preferencias;
    }

    public boolean isGerarQuizzes() { return gerarQuizzes; }

    public void setGerarQuizzes(boolean gerarQuizzes) { this.gerarQuizzes = gerarQuizzes; }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getNivelConhecimento() {
        return nivelConhecimento;
    }

    public void setNivelConhecimento(String nivelConhecimento) {
        this.nivelConhecimento = nivelConhecimento;
    }

    public String getConhecimentosPrevios() {
        return conhecimentosPrevios;
    }

    public void setConhecimentosPrevios(String conhecimentosPrevios) {
        this.conhecimentosPrevios = conhecimentosPrevios;
    }

    public Integer getDisponibilidadeSemanalHoras() {
        return disponibilidadeSemanalHoras;
    }

    public void setDisponibilidadeSemanalHoras(Integer disponibilidadeSemanalHoras) {
        this.disponibilidadeSemanalHoras = disponibilidadeSemanalHoras;
    }

    public Integer getPrazoSemanas() {
        return prazoSemanas;
    }

    public void setPrazoSemanas(Integer prazoSemanas) {
        this.prazoSemanas = prazoSemanas;
    }

    public String getPreferencias() {
        return preferencias;
    }

    public void setPreferencias(String preferencias) {
        this.preferencias = preferencias;
    }
}
