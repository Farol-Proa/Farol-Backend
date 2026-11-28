package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.MensagemMentoria;
import java.time.LocalDateTime;

public class MensagemMentoriaDTO {
    private Long id;
    private Long vinculoId;
    private Long remetenteId;
    private String remetenteNome;
    private String remetenteEmail;
    private Long destinatarioId;
    private String destinatarioNome;
    private String conteudo;
    private Boolean lida;
    private LocalDateTime criadoEm;

    public MensagemMentoriaDTO() {
    }

    public MensagemMentoriaDTO(MensagemMentoria msg) {
        this.id = msg.getId();
        if (msg.getVinculo() != null) {
            this.vinculoId = msg.getVinculo().getId();
        }
        if (msg.getRemetente() != null) {
            this.remetenteId = msg.getRemetente().getId();
            this.remetenteNome = msg.getRemetente().getNome();
            this.remetenteEmail = msg.getRemetente().getEmail();
        }
        if (msg.getDestinatario() != null) {
            this.destinatarioId = msg.getDestinatario().getId();
            this.destinatarioNome = msg.getDestinatario().getNome();
        }
        this.conteudo = msg.getConteudo();
        this.lida = msg.getLida();
        this.criadoEm = msg.getCriadoEm();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVinculoId() {
        return vinculoId;
    }

    public void setVinculoId(Long vinculoId) {
        this.vinculoId = vinculoId;
    }

    public Long getRemetenteId() {
        return remetenteId;
    }

    public void setRemetenteId(Long remetenteId) {
        this.remetenteId = remetenteId;
    }

    public String getRemetenteNome() {
        return remetenteNome;
    }

    public void setRemetenteNome(String remetenteNome) {
        this.remetenteNome = remetenteNome;
    }

    public String getRemetenteEmail() {
        return remetenteEmail;
    }

    public void setRemetenteEmail(String remetenteEmail) {
        this.remetenteEmail = remetenteEmail;
    }

    public Long getDestinatarioId() {
        return destinatarioId;
    }

    public void setDestinatarioId(Long destinatarioId) {
        this.destinatarioId = destinatarioId;
    }

    public String getDestinatarioNome() {
        return destinatarioNome;
    }

    public void setDestinatarioNome(String destinatarioNome) {
        this.destinatarioNome = destinatarioNome;
    }

    public String getConteudo() {
        return conteudo;
    }

    public void setConteudo(String conteudo) {
        this.conteudo = conteudo;
    }

    public Boolean getLida() {
        return lida;
    }

    public void setLida(Boolean lida) {
        this.lida = lida;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }
}
