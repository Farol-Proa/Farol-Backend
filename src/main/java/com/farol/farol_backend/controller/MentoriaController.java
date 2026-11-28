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

    @PostMapping("/solicitar-analise")
    public ResponseEntity<java.util.Map<String, String>> solicitarAnalise(Authentication auth) {
        mentoriaService.solicitarAnaliseMentor(auth.getName());
        return ResponseEntity.ok(java.util.Map.of("mensagem", "Solicitação de análise enviada com sucesso para a equipe do Farol."));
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

    @GetMapping("/decisao-admin/detalhes")
    public ResponseEntity<DetalhesDecisaoMentorDTO> obterDetalhesDecisao(
            @RequestParam("token") String token) {
        return ResponseEntity.ok(mentoriaService.obterDetalhesDecisaoPorToken(token));
    }

    @PostMapping("/decisao-admin/executar")
    public ResponseEntity<ResultadoDecisaoMentorDTO> executarDecisao(
            @Valid @RequestBody ExecutarDecisaoMentorDTO dto) {
        return ResponseEntity.ok(mentoriaService.executarDecisaoPorToken(dto));
    }

    @PatchMapping("/admin/mentores/{id}/status")
    public ResponseEntity<PerfilMentorRespostaDTO> atualizarStatusMentor(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarStatusMentorDTO dto,
            Authentication auth) {
        String emailSolicitante = auth != null ? auth.getName() : null;
        return ResponseEntity.ok(mentoriaService.atualizarStatusMentor(id, dto, emailSolicitante));
    }

    // -------------------------------------------------------------
    // CHAT / MENSAGENS
    // -------------------------------------------------------------
    @GetMapping("/vinculos/{vinculoId}/mensagens")
    public ResponseEntity<List<MensagemMentoriaDTO>> listarMensagens(
            @PathVariable Long vinculoId,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.listarMensagens(vinculoId, auth.getName()));
    }

    @PostMapping("/vinculos/{vinculoId}/mensagens")
    public ResponseEntity<MensagemMentoriaDTO> enviarMensagem(
            @PathVariable Long vinculoId,
            @Valid @RequestBody EnviarMensagemMentoriaDTO dto,
            Authentication auth) {
        MensagemMentoriaDTO resposta = mentoriaService.enviarMensagem(vinculoId, dto, auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    // -------------------------------------------------------------
    // REUNIÕES
    // -------------------------------------------------------------
    @GetMapping("/vinculos/{vinculoId}/reunioes")
    public ResponseEntity<List<ReuniaoMentoriaDTO>> listarReunioes(
            @PathVariable Long vinculoId,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.listarReunioes(vinculoId, auth.getName()));
    }

    @PostMapping("/vinculos/{vinculoId}/reunioes")
    public ResponseEntity<ReuniaoMentoriaDTO> criarReuniao(
            @PathVariable Long vinculoId,
            @Valid @RequestBody CriarReuniaoMentoriaDTO dto,
            Authentication auth) {
        ReuniaoMentoriaDTO resposta = mentoriaService.criarReuniao(vinculoId, dto, auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @PatchMapping("/reunioes/{reuniaoId}/status")
    public ResponseEntity<ReuniaoMentoriaDTO> atualizarStatusReuniao(
            @PathVariable Long reuniaoId,
            @Valid @RequestBody AtualizarStatusReuniaoDTO dto,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.atualizarStatusReuniao(reuniaoId, dto, auth.getName()));
    }

    // -------------------------------------------------------------
    // ORIENTAÇÕES
    // -------------------------------------------------------------
    @GetMapping("/vinculos/{vinculoId}/orientacoes")
    public ResponseEntity<List<OrientacaoMentoriaDTO>> listarOrientacoes(
            @PathVariable Long vinculoId,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.listarOrientacoes(vinculoId, auth.getName()));
    }

    @PostMapping("/vinculos/{vinculoId}/orientacoes")
    public ResponseEntity<OrientacaoMentoriaDTO> criarOrientacao(
            @PathVariable Long vinculoId,
            @Valid @RequestBody CriarOrientacaoMentoriaDTO dto,
            Authentication auth) {
        OrientacaoMentoriaDTO resposta = mentoriaService.criarOrientacao(vinculoId, dto, auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @PatchMapping("/orientacoes/{orientacaoId}/status")
    public ResponseEntity<OrientacaoMentoriaDTO> atualizarStatusOrientacao(
            @PathVariable Long orientacaoId,
            @Valid @RequestBody AtualizarStatusOrientacaoDTO dto,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.atualizarStatusOrientacao(orientacaoId, dto, auth.getName()));
    }

    // -------------------------------------------------------------
    // ACOMPANHAMENTO DO MENTORADO
    // -------------------------------------------------------------
    @GetMapping("/mentor/mentorados/{mentoradoId}/objetivos")
    public ResponseEntity<List<MapaArvoreDTO>> listarObjetivosMentorado(
            @PathVariable Long mentoradoId,
            Authentication auth) {
        return ResponseEntity.ok(mentoriaService.listarObjetivosMentorado(mentoradoId, auth.getName()));
    }
}
