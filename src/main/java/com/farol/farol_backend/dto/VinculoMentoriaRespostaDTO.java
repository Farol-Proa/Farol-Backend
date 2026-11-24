package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.StatusVinculoMentoria;
import com.farol.farol_backend.model.VinculoMentoria;
import java.time.LocalDateTime;

public class VinculoMentoriaRespostaDTO {
    private Long id;
    private Long mentoradoId;
    private String mentoradoNome;
    private String mentoradoEmail;
    private Long mentorId;
    private String mentorNome;
    private String mentorEmail;
    private String mentorCargo;
    private String mentorArea;
    private Long solicitacaoId;
    private String objetivo;
    private String linkReuniao;
    private StatusVinculoMentoria status;
    private LocalDateTime iniciadoEm;
    private LocalDateTime encerradoEm;

    public VinculoMentoriaRespostaDTO() {
    }

    public VinculoMentoriaRespostaDTO(VinculoMentoria v) {
        this.id = v.getId();
        if (v.getMentorado() != null) {
            this.mentoradoId = v.getMentorado().getId();
            this.mentoradoNome = v.getMentorado().getNome();
            this.mentoradoEmail = v.getMentorado().getEmail();
        }
        if (v.getMentor() != null) {
            this.mentorId = v.getMentor().getId();
            this.mentorCargo = v.getMentor().getCargo();
            this.mentorArea = v.getMentor().getArea();
            if (v.getMentor().getUsuario() != null) {
                this.mentorNome = v.getMentor().getUsuario().getNome();
                this.mentorEmail = v.getMentor().getUsuario().getEmail();
            }
        }
        if (v.getSolicitacao() != null) {
            this.solicitacaoId = v.getSolicitacao().getId();
            this.objetivo = v.getSolicitacao().getObjetivo();
        }
        this.linkReuniao = v.getLinkReuniao();
        this.status = v.getStatus();
        this.iniciadoEm = v.getIniciadoEm();
        this.encerradoEm = v.getEncerradoEm();
    }

    public Long getId() {
        return id;
    }

    public Long getMentoradoId() {
        return mentoradoId;
    }

    public String getMentoradoNome() {
        return mentoradoNome;
    }

    public String getMentoradoEmail() {
        return mentoradoEmail;
    }

    public Long getMentorId() {
        return mentorId;
    }

    public String getMentorNome() {
        return mentorNome;
    }

    public String getMentorEmail() {
        return mentorEmail;
    }

    public String getMentorCargo() {
        return mentorCargo;
    }

    public String getMentorArea() {
        return mentorArea;
    }

    public Long getSolicitacaoId() {
        return solicitacaoId;
    }

    public String getObjetivo() {
        return objetivo;
    }

    public String getLinkReuniao() {
        return linkReuniao;
    }

    public StatusVinculoMentoria getStatus() {
        return status;
    }

    public LocalDateTime getIniciadoEm() {
        return iniciadoEm;
    }

    public LocalDateTime getEncerradoEm() {
        return encerradoEm;
    }
}
