package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.PerfilMentor;
import com.farol.farol_backend.model.StatusMentor;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PerfilMentorRespostaDTO {
    private Long id;
    private Long usuarioId;
    private String nome;
    private String email;
    private String linkedin;
    private String cargo;
    private String area;
    private List<String> habilidades;
    private String bio;
    private List<String> disponibilidade;
    private String linkReuniaoPadrao;
    private StatusMentor status;
    private String motivoRejeicao;
    private LocalDateTime criadoEm;
    private Boolean analiseEnviada;

    public PerfilMentorRespostaDTO() {
    }

    public PerfilMentorRespostaDTO(PerfilMentor perfil) {
        this.id = perfil.getId();
        if (perfil.getUsuario() != null) {
            this.usuarioId = perfil.getUsuario().getId();
            this.nome = perfil.getUsuario().getNome();
            this.email = perfil.getUsuario().getEmail();
        }
        this.linkedin = perfil.getLinkedin();
        this.cargo = perfil.getCargo();
        this.area = perfil.getArea();
        this.habilidades = perfil.getHabilidades() != null && !perfil.getHabilidades().isBlank()
                ? Arrays.stream(perfil.getHabilidades().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList()
                : Collections.emptyList();
        this.bio = perfil.getBio();
        this.disponibilidade = perfil.getDisponibilidade() != null && !perfil.getDisponibilidade().isBlank()
                ? Arrays.stream(perfil.getDisponibilidade().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .toList()
                : Collections.emptyList();
        this.linkReuniaoPadrao = perfil.getLinkReuniaoPadrao();
        this.status = perfil.getStatus();
        this.motivoRejeicao = perfil.getMotivoRejeicao();
        this.criadoEm = perfil.getCriadoEm();
    }

    public PerfilMentorRespostaDTO(PerfilMentor perfil, Boolean analiseEnviada) {
        this(perfil);
        this.analiseEnviada = analiseEnviada;
    }

    public static PerfilMentorRespostaDTO paraDiretorio(PerfilMentor perfil) {
        PerfilMentorRespostaDTO resposta = new PerfilMentorRespostaDTO(perfil);
        resposta.email = null;
        resposta.linkReuniaoPadrao = null;
        resposta.motivoRejeicao = null;
        return resposta;
    }

    public Boolean getAnaliseEnviada() {
        return analiseEnviada;
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getLinkedin() {
        return linkedin;
    }

    public String getCargo() {
        return cargo;
    }

    public String getArea() {
        return area;
    }

    public List<String> getHabilidades() {
        return habilidades;
    }

    public String getBio() {
        return bio;
    }

    public List<String> getDisponibilidade() {
        return disponibilidade;
    }

    public String getLinkReuniaoPadrao() {
        return linkReuniaoPadrao;
    }

    public StatusMentor getStatus() {
        return status;
    }

    public String getMotivoRejeicao() {
        return motivoRejeicao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
