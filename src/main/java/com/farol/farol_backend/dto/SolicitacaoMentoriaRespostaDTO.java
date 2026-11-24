package com.farol.farol_backend.dto;

import com.farol.farol_backend.model.SolicitacaoMentoria;
import com.farol.farol_backend.model.StatusSolicitacaoMentoria;
import java.time.LocalDateTime;

public class SolicitacaoMentoriaRespostaDTO {
    private Long id;
    private Long mentoradoId;
    private String mentoradoNome;
    private String mentoradoEmail;
    private Long mentorId;
    private String mentorNome;
    private String mentorCargo;
    private String mentorArea;
    private String objetivo;
    private StatusSolicitacaoMentoria status;
    private LocalDateTime criadoEm;
    private LocalDateTime respondidoEm;

    public SolicitacaoMentoriaRespostaDTO() {
    }

    public SolicitacaoMentoriaRespostaDTO(SolicitacaoMentoria s) {
        this.id = s.getId();
        if (s.getMentorado() != null) {
            this.mentoradoId = s.getMentorado().getId();
            this.mentoradoNome = s.getMentorado().getNome();
            this.mentoradoEmail = s.getMentorado().getEmail();
        }
        if (s.getMentor() != null) {
            this.mentorId = s.getMentor().getId();
            this.mentorCargo = s.getMentor().getCargo();
            this.mentorArea = s.getMentor().getArea();
            if (s.getMentor().getUsuario() != null) {
                this.mentorNome = s.getMentor().getUsuario().getNome();
            }
        }
        this.objetivo = s.getObjetivo();
        this.status = s.getStatus();
        this.criadoEm = s.getCriadoEm();
        this.respondidoEm = s.getRespondidoEm();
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

    public String getMentorCargo() {
        return mentorCargo;
    }

    public String getMentorArea() {
        return mentorArea;
    }

    public String getObjetivo() {
        return objetivo;
    }

    public StatusSolicitacaoMentoria getStatus() {
        return status;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getRespondidoEm() {
        return respondidoEm;
    }
}
