package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.*;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.PerfilMentorRepository;
import com.farol.farol_backend.repository.SolicitacaoMentoriaRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.repository.VinculoMentoriaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MentoriaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MentoriaService.class);

    private final PerfilMentorRepository perfilMentorRepository;
    private final SolicitacaoMentoriaRepository solicitacaoMentoriaRepository;
    private final VinculoMentoriaRepository vinculoMentoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ContaTokenService contaTokenService;

    public MentoriaService(PerfilMentorRepository perfilMentorRepository,
                           SolicitacaoMentoriaRepository solicitacaoMentoriaRepository,
                           VinculoMentoriaRepository vinculoMentoriaRepository,
                           UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder,
                           ContaTokenService contaTokenService) {
        this.perfilMentorRepository = perfilMentorRepository;
        this.solicitacaoMentoriaRepository = solicitacaoMentoriaRepository;
        this.vinculoMentoriaRepository = vinculoMentoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.contaTokenService = contaTokenService;
    }

    @Transactional
    public PerfilMentorRespostaDTO cadastrarMentor(CadastroMentorDTO dto, String emailAutenticado) {
        Usuario usuario;
        boolean novoUsuario = false;

        if (emailAutenticado != null && !emailAutenticado.isBlank()) {
            usuario = usuarioRepository.findByEmail(emailAutenticado)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário autenticado não encontrado."));
        } else {
            if (dto.getEmail() == null || dto.getEmail().isBlank() ||
                dto.getSenha() == null || dto.getSenha().isBlank() ||
                dto.getNome() == null || dto.getNome().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome, e-mail e senha são obrigatórios para novo cadastro.");
            }

            if (usuarioRepository.existsByEmailIgnoreCase(dto.getEmail())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado no Farol.");
            }

            usuario = new Usuario();
            usuario.setNome(dto.getNome().trim());
            usuario.setEmail(dto.getEmail().trim().toLowerCase());
            usuario.setSenhaHash(passwordEncoder.encode(dto.getSenha()));
            usuario.setStatus(StatusUsuario.ATIVO);
            usuario.setEmailVerificado(false);
            usuario.setDataNascimento(dto.getDataNascimento() != null ? dto.getDataNascimento() : LocalDate.of(2000, 1, 1));
            usuario.setCriadoEm(LocalDateTime.now());
            usuario.setAtualizadoEm(LocalDateTime.now());
            usuario = usuarioRepository.save(usuario);
            novoUsuario = true;
        }

        if (perfilMentorRepository.existsByUsuario(usuario)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este usuário já possui um perfil de mentor cadastrado.");
        }

        PerfilMentor perfil = new PerfilMentor();
        perfil.setUsuario(usuario);
        perfil.setLinkedin(dto.getLinkedin().trim());
        perfil.setCargo(dto.getCargo().trim());
        perfil.setArea(dto.getArea().trim());
        perfil.setHabilidades(dto.getHabilidades() != null ? String.join(", ", dto.getHabilidades()) : "");
        perfil.setBio(dto.getBio().trim());
        perfil.setDisponibilidade(dto.getDisponibilidade() != null ? String.join(", ", dto.getDisponibilidade()) : "");
        perfil.setLinkReuniaoPadrao(dto.getLinkReuniaoPadrao().trim());
        perfil.setStatus(StatusMentor.PENDENTE);

        PerfilMentor salvo = perfilMentorRepository.save(perfil);

        if (novoUsuario) {
            final Usuario usuarioFinal = usuario;
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            contaTokenService.enviarCodigoVerificacao(usuarioFinal);
                        } catch (Exception erro) {
                            LOGGER.warn("Não foi possível enviar o código de verificação para o novo mentor: {}", usuarioFinal.getEmail(), erro);
                        }
                    }
                });
            } else {
                try {
                    contaTokenService.enviarCodigoVerificacao(usuarioFinal);
                } catch (Exception erro) {
                    LOGGER.warn("Não foi possível enviar o código de verificação para o novo mentor: {}", usuarioFinal.getEmail(), erro);
                }
            }
        }

        return new PerfilMentorRespostaDTO(salvo);
    }

    @Transactional(readOnly = true)
    public PerfilMentorRespostaDTO obterPerfilAtual(String email) {
        PerfilMentor perfil = perfilMentorRepository.findByUsuarioEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil de mentor não encontrado para o usuário logado."));
        return new PerfilMentorRespostaDTO(perfil);
    }

    @Transactional(readOnly = true)
    public List<PerfilMentorRespostaDTO> listarMentoresAprovados() {
        return perfilMentorRepository.findByStatus(StatusMentor.APROVADO)
                .stream()
                .map(PerfilMentorRespostaDTO::new)
                .toList();
    }

    @Transactional
    public SolicitacaoMentoriaRespostaDTO enviarSolicitacao(SolicitacaoMentoriaDTO dto, String emailMentorado) {
        Usuario mentorado = usuarioRepository.findByEmail(emailMentorado)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário mentorado não encontrado."));

        PerfilMentor mentor = perfilMentorRepository.findById(dto.getMentorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mentor não encontrado."));

        if (mentor.getStatus() != StatusMentor.APROVADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O mentor selecionado não está disponível para receber solicitações.");
        }

        if (mentor.getUsuario().getId().equals(mentorado.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Você não pode solicitar mentoria para si mesmo.");
        }

        // Regra 2.4: Um mentorado poderá possuir somente UM vínculo de mentoria ativo por vez
        if (vinculoMentoriaRepository.existsByMentoradoIdAndStatus(mentorado.getId(), StatusVinculoMentoria.ATIVO)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Você já possui uma mentoria ativa no momento. Conclua a mentoria atual antes de solicitar uma nova.");
        }

        // Regra 2.3: Não permita solicitações duplicadas pendentes para o mesmo mentorado e mentor
        if (solicitacaoMentoriaRepository.existsByMentoradoIdAndMentorIdAndStatus(mentorado.getId(), mentor.getId(), StatusSolicitacaoMentoria.PENDENTE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Você já possui uma solicitação pendente para este mentor.");
        }

        SolicitacaoMentoria solicitacao = new SolicitacaoMentoria();
        solicitacao.setMentorado(mentorado);
        solicitacao.setMentor(mentor);
        solicitacao.setObjetivo(dto.getObjetivo().trim());
        solicitacao.setStatus(StatusSolicitacaoMentoria.PENDENTE);

        SolicitacaoMentoria salva = solicitacaoMentoriaRepository.save(solicitacao);
        return new SolicitacaoMentoriaRespostaDTO(salva);
    }

    @Transactional
    public SolicitacaoMentoriaRespostaDTO cancelarSolicitacao(Long solicitacaoId, String emailMentorado) {
        SolicitacaoMentoria solicitacao = solicitacaoMentoriaRepository.findById(solicitacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação de mentoria não encontrada."));

        if (!solicitacao.getMentorado().getEmail().equalsIgnoreCase(emailMentorado)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para cancelar esta solicitação.");
        }

        if (solicitacao.getStatus() != StatusSolicitacaoMentoria.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Apenas solicitações com status PENDENTE podem ser canceladas.");
        }

        solicitacao.setStatus(StatusSolicitacaoMentoria.CANCELADA);
        solicitacao.setRespondidoEm(LocalDateTime.now());
        SolicitacaoMentoria salva = solicitacaoMentoriaRepository.save(solicitacao);
        return new SolicitacaoMentoriaRespostaDTO(salva);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoMentoriaRespostaDTO> listarSolicitacoesDoMentorado(String emailMentorado) {
        return solicitacaoMentoriaRepository.findByMentoradoEmailOrderByCriadoEmDesc(emailMentorado)
                .stream()
                .map(SolicitacaoMentoriaRespostaDTO::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoMentoriaRespostaDTO> listarSolicitacoesDoMentor(String emailMentor) {
        return solicitacaoMentoriaRepository.findByMentorUsuarioEmailOrderByCriadoEmDesc(emailMentor)
                .stream()
                .map(SolicitacaoMentoriaRespostaDTO::new)
                .toList();
    }

    @Transactional
    public SolicitacaoMentoriaRespostaDTO responderSolicitacao(Long solicitacaoId, ResponderSolicitacaoDTO dto, String emailMentor) {
        SolicitacaoMentoria solicitacao = solicitacaoMentoriaRepository.findById(solicitacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação não encontrada."));

        if (!solicitacao.getMentor().getUsuario().getEmail().equalsIgnoreCase(emailMentor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para responder a esta solicitação.");
        }

        if (solicitacao.getMentor().getStatus() != StatusMentor.APROVADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seu perfil de mentor precisa estar aprovado para aceitar mentorias.");
        }

        if (solicitacao.getStatus() != StatusSolicitacaoMentoria.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Esta solicitação já foi respondida ou cancelada.");
        }

        if (Boolean.FALSE.equals(dto.getAceitar())) {
            solicitacao.setStatus(StatusSolicitacaoMentoria.RECUSADA);
            solicitacao.setRespondidoEm(LocalDateTime.now());
            return new SolicitacaoMentoriaRespostaDTO(solicitacaoMentoriaRepository.save(solicitacao));
        }

        // Caso aceitar == true
        if (dto.getLinkReuniao() == null || dto.getLinkReuniao().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O link da reunião é obrigatório no momento da aceitação.");
        }

        // Validação transacional de concorrência: o mentorado já tem mentoria ativa?
        if (vinculoMentoriaRepository.existsByMentoradoIdAndStatus(solicitacao.getMentorado().getId(), StatusVinculoMentoria.ATIVO)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O mentorado já possui outro vínculo de mentoria ativo no momento.");
        }

        solicitacao.setStatus(StatusSolicitacaoMentoria.ACEITA);
        solicitacao.setRespondidoEm(LocalDateTime.now());
        solicitacaoMentoriaRepository.save(solicitacao);

        VinculoMentoria vinculo = new VinculoMentoria();
        vinculo.setMentorado(solicitacao.getMentorado());
        vinculo.setMentor(solicitacao.getMentor());
        vinculo.setSolicitacao(solicitacao);
        vinculo.setLinkReuniao(dto.getLinkReuniao().trim());
        vinculo.setStatus(StatusVinculoMentoria.ATIVO);
        vinculoMentoriaRepository.save(vinculo);

        return new SolicitacaoMentoriaRespostaDTO(solicitacao);
    }

    @Transactional(readOnly = true)
    public VinculoMentoriaRespostaDTO obterVinculoAtivoMentorado(String emailMentorado) {
        return vinculoMentoriaRepository.findByMentoradoEmailAndStatus(emailMentorado, StatusVinculoMentoria.ATIVO)
                .map(VinculoMentoriaRespostaDTO::new)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<VinculoMentoriaRespostaDTO> listarMentoradosVinculados(String emailMentor) {
        return vinculoMentoriaRepository.findByMentorUsuarioEmailOrderByIniciadoEmDesc(emailMentor)
                .stream()
                .map(VinculoMentoriaRespostaDTO::new)
                .toList();
    }

    @Transactional
    public VinculoMentoriaRespostaDTO atualizarLinkReuniao(Long vinculoId, AtualizarLinkReuniaoDTO dto, String emailMentor) {
        VinculoMentoria vinculo = vinculoMentoriaRepository.findById(vinculoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vínculo de mentoria não encontrado."));

        if (!vinculo.getMentor().getUsuario().getEmail().equalsIgnoreCase(emailMentor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para alterar o link deste vínculo.");
        }

        if (vinculo.getStatus() != StatusVinculoMentoria.ATIVO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não é possível alterar o link de um vínculo que já foi encerrado.");
        }

        vinculo.setLinkReuniao(dto.getLinkReuniao().trim());
        return new VinculoMentoriaRespostaDTO(vinculoMentoriaRepository.save(vinculo));
    }

    @Transactional
    public VinculoMentoriaRespostaDTO encerrarVinculo(Long vinculoId, String emailSolicitante) {
        VinculoMentoria vinculo = vinculoMentoriaRepository.findById(vinculoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vínculo de mentoria não encontrado."));

        boolean ehMentorado = vinculo.getMentorado().getEmail().equalsIgnoreCase(emailSolicitante);
        boolean ehMentor = vinculo.getMentor().getUsuario().getEmail().equalsIgnoreCase(emailSolicitante);

        if (!ehMentorado && !ehMentor) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Você não tem permissão para encerrar este vínculo.");
        }

        if (vinculo.getStatus() == StatusVinculoMentoria.ENCERRADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este vínculo já está encerrado.");
        }

        vinculo.setStatus(StatusVinculoMentoria.ENCERRADO);
        vinculo.setEncerradoEm(LocalDateTime.now());
        return new VinculoMentoriaRespostaDTO(vinculoMentoriaRepository.save(vinculo));
    }

    @Transactional
    public PerfilMentorRespostaDTO atualizarStatusMentor(Long mentorId, AtualizarStatusMentorDTO dto) {
        PerfilMentor perfil = perfilMentorRepository.findById(mentorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil de mentor não encontrado."));

        perfil.setStatus(dto.getStatus());
        if (dto.getStatus() == StatusMentor.REJEITADO) {
            perfil.setMotivoRejeicao(dto.getMotivoRejeicao());
        } else {
            perfil.setMotivoRejeicao(null);
        }

        return new PerfilMentorRespostaDTO(perfilMentorRepository.save(perfil));
    }
}
