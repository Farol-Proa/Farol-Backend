package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.*;
import com.farol.farol_backend.service.MentoriaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mentoria")
public class MentoriaController {

    private final MentoriaService mentoriaService;

    public MentoriaController(MentoriaService mentoriaService) {
        this.mentoriaService = mentoriaService;
    }

    @PostMapping("/cadastro")
    public ResponseEntity<PerfilMentorRespostaDTO> cadastrarMentor(
            @Valid @RequestBody CadastroMentorDTO dto,
            Authentication auth) {
        String emailAutenticado = auth != null ? auth.getName() : null;
        PerfilMentorRespostaDTO resposta = mentoriaService.cadastrarMentor(dto, emailAutenticado);
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @GetMapping("/perfil-atual")
    public ResponseEntity<PerfilMentorRespostaDTO> obterPerfilAtual(Authentication auth) {
        PerfilMentorRespostaDTO resposta = mentoriaService.obterPerfilAtual(auth.getName());
        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/mentores")
    public ResponseEntity<List<PerfilMentorRespostaDTO>> listarMentoresAprovados() {
        return ResponseEntity.ok(mentoriaService.listarMentoresAprovados());
    }

    @PostMapping("/solicitacoes")
    public ResponseEntity<SolicitacaoMentoriaRespostaDTO> enviarSolicitacao(
            @Valid @RequestBody SolicitacaoMentoriaDTO dto,
            Authentication auth) {
        SolicitacaoMentoriaRespostaDTO resposta = mentoriaService.enviarSolicitacao(dto, auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @GetMapping("/solicitacoes/minhas")
    public ResponseEntity<List<SolicitacaoMentoriaRespostaDTO>> listarMinhasSolicitacoes(Authentication auth) {
        return ResponseEntity.ok(mentoriaService.listarSolicitacoesDoMentorado(auth.getName()));
    }

    @PostMapping("/solicitacoes/{id}/cancelar")
    public ResponseEntity<SolicitacaoMentoriaRespostaDTO> cancelarSolicitacao(
            @PathVariable Long id,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.cancelarSolicitacao(id, auth.getName()));
    }

    @GetMapping("/mentor/solicitacoes")
    public ResponseEntity<List<SolicitacaoMentoriaRespostaDTO>> listarSolicitacoesDoMentor(Authentication auth) {
        return ResponseEntity.ok(mentoriaService.listarSolicitacoesDoMentor(auth.getName()));
    }

    @PostMapping("/mentor/solicitacoes/{id}/responder")
    public ResponseEntity<SolicitacaoMentoriaRespostaDTO> responderSolicitacao(
            @PathVariable Long id,
            @Valid @RequestBody ResponderSolicitacaoDTO dto,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.responderSolicitacao(id, dto, auth.getName()));
    }

    @GetMapping("/mentor/mentorados")
    public ResponseEntity<List<VinculoMentoriaRespostaDTO>> listarMentoradosVinculados(Authentication auth) {
        return ResponseEntity.ok(mentoriaService.listarMentoradosVinculados(auth.getName()));
    }

    @PatchMapping("/mentor/vinculos/{id}/link")
    public ResponseEntity<VinculoMentoriaRespostaDTO> atualizarLinkReuniao(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarLinkReuniaoDTO dto,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.atualizarLinkReuniao(id, dto, auth.getName()));
    }

    @GetMapping("/meu-vinculo")
    public ResponseEntity<VinculoMentoriaRespostaDTO> obterVinculoAtivoMentorado(Authentication auth) {
        VinculoMentoriaRespostaDTO vinculo = mentoriaService.obterVinculoAtivoMentorado(auth.getName());
        if (vinculo == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(vinculo);
    }

    @PostMapping("/vinculos/{id}/encerrar")
    public ResponseEntity<VinculoMentoriaRespostaDTO> encerrarVinculo(
            @PathVariable Long id,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.encerrarVinculo(id, auth.getName()));
    }

    @PatchMapping("/admin/mentores/{id}/status")
    public ResponseEntity<PerfilMentorRespostaDTO> atualizarStatusMentor(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarStatusMentorDTO dto) {
        return ResponseEntity.ok(mentoriaService.atualizarStatusMentor(id, dto));
    }
}
