package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.*;
import com.farol.farol_backend.event.UsuarioEmailVerificadoEvent;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.PerfilMentorRepository;
import com.farol.farol_backend.repository.SolicitacaoMentoriaRepository;
import com.farol.farol_backend.repository.TokenAprovacaoMentorRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.repository.VinculoMentoriaRepository;
import com.farol.farol_backend.service.email.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
public class MentoriaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MentoriaService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PerfilMentorRepository perfilMentorRepository;
    private final SolicitacaoMentoriaRepository solicitacaoMentoriaRepository;
    private final VinculoMentoriaRepository vinculoMentoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ContaTokenService contaTokenService;
    private final TokenAprovacaoMentorRepository tokenAprovacaoMentorRepository;
    private final EmailService emailService;
    private final String adminEmail;
    private final String frontendUrl;
    private final int tokenValidadeDias;

    public MentoriaService(PerfilMentorRepository perfilMentorRepository,
                           SolicitacaoMentoriaRepository solicitacaoMentoriaRepository,
                           VinculoMentoriaRepository vinculoMentoriaRepository,
                           UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder,
                           ContaTokenService contaTokenService) {
        this(perfilMentorRepository, solicitacaoMentoriaRepository, vinculoMentoriaRepository,
                usuarioRepository, passwordEncoder, contaTokenService, null, null,
                "farolautenticacao@gmail.com", "http://localhost:5173", 7);
    }

    @Autowired
    public MentoriaService(PerfilMentorRepository perfilMentorRepository,
                           SolicitacaoMentoriaRepository solicitacaoMentoriaRepository,
                           VinculoMentoriaRepository vinculoMentoriaRepository,
                           UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder,
                           ContaTokenService contaTokenService,
                           TokenAprovacaoMentorRepository tokenAprovacaoMentorRepository,
                           EmailService emailService,
                           @Value("${farol.admin.email:farolautenticacao@gmail.com}") String adminEmail,
                           @Value("${farol.frontend-url:http://localhost:5173}") String frontendUrl,
                           @Value("${farol.admin.token-validade-dias:7}") int tokenValidadeDias) {
        this.perfilMentorRepository = perfilMentorRepository;
        this.solicitacaoMentoriaRepository = solicitacaoMentoriaRepository;
        this.vinculoMentoriaRepository = vinculoMentoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.contaTokenService = contaTokenService;
        this.tokenAprovacaoMentorRepository = tokenAprovacaoMentorRepository;
        this.emailService = emailService;
        this.adminEmail = adminEmail != null ? adminEmail.trim().toLowerCase() : "farolautenticacao@gmail.com";
        this.frontendUrl = frontendUrl != null ? frontendUrl.replaceAll("/$", "") : "http://localhost:5173";
        this.tokenValidadeDias = tokenValidadeDias > 0 ? tokenValidadeDias : 7;
    }

    @EventListener
    public void aoVerificarEmailUsuario(UsuarioEmailVerificadoEvent event) {
        if (event == null || event.getUsuarioId() == null) {
            return;
        }
        perfilMentorRepository.findByUsuarioId(event.getUsuarioId()).ifPresent(perfil -> {
            if (perfil.getStatus() == StatusMentor.PENDENTE) {
                LOGGER.info("Usuário ID {} confirmou e-mail. Disparando notificação de aprovação de mentor ao admin.", event.getUsuarioId());
                notificarAdminNovoMentor(perfil);
            }
        });
    }

    @Transactional
    public void notificarAdminNovoMentor(PerfilMentor perfil) {
        if (perfil == null || perfil.getId() == null) {
            return;
        }
        if (tokenAprovacaoMentorRepository == null) {
            LOGGER.warn("TokenAprovacaoMentorRepository não disponível para geração de tokens de mentor.");
            return;
        }

        LocalDateTime agora = LocalDateTime.now();
        tokenAprovacaoMentorRepository.invalidarAtivosDoMentor(perfil.getId(), agora);

        String tokenAprovar = gerarTokenSeguro();
        String tokenRejeitar = gerarTokenSeguro();

        LocalDateTime expiraEm = agora.plusDays(tokenValidadeDias);

        TokenAprovacaoMentor tAprovar = new TokenAprovacaoMentor(
                perfil,
                calcularSha256(tokenAprovar),
                "APROVAR",
                agora,
                expiraEm
        );
        TokenAprovacaoMentor tRejeitar = new TokenAprovacaoMentor(
                perfil,
                calcularSha256(tokenRejeitar),
                "REJEITAR",
                agora,
                expiraEm
        );

        tokenAprovacaoMentorRepository.save(tAprovar);
        tokenAprovacaoMentorRepository.save(tRejeitar);

        String linkAprovar = frontendUrl + "/confirmar-mentor?token=" + tokenAprovar + "&acao=aprovar";
        String linkRejeitar = frontendUrl + "/confirmar-mentor?token=" + tokenRejeitar + "&acao=rejeitar";

        if (emailService != null) {
            emailService.enviarNotificacaoNovoMentorAdmin(adminEmail, perfil, linkAprovar, linkRejeitar);
        }
        LOGGER.info("Notificação de análise de mentor enviada para {} referente ao mentor ID {}", adminEmail, perfil.getId());
    }

    @Transactional(readOnly = true)
    public DetalhesDecisaoMentorDTO obterDetalhesDecisaoPorToken(String tokenRaw) {
        if (tokenRaw == null || tokenRaw.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token de confirmação não informado ou inválido.");
        }
        if (tokenAprovacaoMentorRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Serviço de validação indisponível.");
        }

        String hash = calcularSha256(tokenRaw.trim());
        TokenAprovacaoMentor token = tokenAprovacaoMentorRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Link de confirmação inválido, expirado ou já utilizado."));

        if (token.isUsado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este link de confirmação já foi utilizado anteriormente.");
        }
        if (token.isExpirado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este link de confirmação expirou por segurança.");
        }

        PerfilMentor mentor = token.getMentor();
        if (mentor.getStatus() != StatusMentor.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este cadastro de mentor já foi avaliado anteriormente.");
        }

        Usuario usuario = mentor.getUsuario();
        return new DetalhesDecisaoMentorDTO(
                true,
                mentor.getId(),
                usuario != null ? usuario.getNome() : "",
                usuario != null ? usuario.getEmail() : "",
                mentor.getCargo(),
                mentor.getArea(),
                token.getAcao(),
                mentor.getStatus().name()
        );
    }

    @Transactional
    public ResultadoDecisaoMentorDTO executarDecisaoPorToken(ExecutarDecisaoMentorDTO dto) {
        if (dto == null || dto.getToken() == null || dto.getToken().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token de confirmação é obrigatório.");
        }
        if (tokenAprovacaoMentorRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Serviço de validação indisponível.");
        }

        String hash = calcularSha256(dto.getToken().trim());
        TokenAprovacaoMentor token = tokenAprovacaoMentorRepository.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Link de confirmação inválido, expirado ou já utilizado."));

        if (token.isUsado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este link de confirmação já foi utilizado anteriormente.");
        }
        if (token.isExpirado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este link de confirmação expirou por segurança.");
        }

        PerfilMentor mentor = token.getMentor();
        if (mentor.getStatus() != StatusMentor.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este cadastro de mentor já foi avaliado anteriormente.");
        }

        LocalDateTime agora = LocalDateTime.now();
        token.setUsadoEm(agora);
        tokenAprovacaoMentorRepository.save(token);

        // Invalida todos os tokens pendentes deste mentor para prevenir decisões duplas
        tokenAprovacaoMentorRepository.invalidarAtivosDoMentor(mentor.getId(), agora);

        Usuario usuario = mentor.getUsuario();
        String emailDestino = usuario != null ? usuario.getEmail() : null;
        String nomeDestino = usuario != null ? usuario.getNome() : "mentor";

        if ("APROVAR".equalsIgnoreCase(token.getAcao())) {
            mentor.setStatus(StatusMentor.APROVADO);
            mentor.setMotivoRejeicao(null);
            perfilMentorRepository.save(mentor);

            if (emailService != null && emailDestino != null) {
                emailService.enviarNotificacaoMentorAprovado(emailDestino, nomeDestino);
            }
            LOGGER.info("Mentor ID {} aprovado com sucesso via token seguro.", mentor.getId());
            return new ResultadoDecisaoMentorDTO(true, "Mentor aprovado com sucesso.", StatusMentor.APROVADO);
        } else if ("REJEITAR".equalsIgnoreCase(token.getAcao())) {
            mentor.setStatus(StatusMentor.REJEITADO);
            String motivo = dto.getMotivoRejeicao() != null ? dto.getMotivoRejeicao().trim() : null;
            mentor.setMotivoRejeicao(motivo);
            perfilMentorRepository.save(mentor);

            if (emailService != null && emailDestino != null) {
                emailService.enviarNotificacaoMentorRejeitado(emailDestino, nomeDestino, motivo);
            }
            LOGGER.info("Mentor ID {} rejeitado via token seguro. Motivo: {}", mentor.getId(), motivo);
            return new ResultadoDecisaoMentorDTO(true, "Cadastro de mentor rejeitado.", StatusMentor.REJEITADO);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ação desconhecida associada ao token.");
        }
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
            contaTokenService.enviarCodigoVerificacao(usuario);
        } else {
            // Usuário existente já autenticado e com e-mail verificado: notifica admin imediatamente
            notificarAdminNovoMentor(salvo);
        }

        return new PerfilMentorRespostaDTO(salvo);
    }

    @Transactional
    public PerfilMentorRespostaDTO obterPerfilAtual(String email) {
        PerfilMentor perfil = perfilMentorRepository.findByUsuarioEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil de mentor não encontrado para o usuário logado."));

        // Se o mentor está PENDENTE, com e-mail verificado e ainda não possui tokens ativos (ex: cadastrado antes da v9)
        if (perfil.getStatus() == StatusMentor.PENDENTE &&
            perfil.getUsuario() != null &&
            perfil.getUsuario().isEmailVerificado() &&
            tokenAprovacaoMentorRepository != null) {
            List<TokenAprovacaoMentor> tokensAtivos = tokenAprovacaoMentorRepository.findByMentorIdAndUsadoEmIsNull(perfil.getId());
            if (tokensAtivos.isEmpty()) {
                LOGGER.info("Mentor pendente ID {} sem tokens ativos detectado em obterPerfilAtual. Gerando tokens e notificando admin.", perfil.getId());
                notificarAdminNovoMentor(perfil);
            }
        }

        return new PerfilMentorRespostaDTO(perfil);
    }

    @Transactional
    public void solicitarAnaliseMentor(String email) {
        PerfilMentor perfil = perfilMentorRepository.findByUsuarioEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil de mentor não encontrado para o usuário logado."));

        if (perfil.getStatus() != StatusMentor.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Apenas mentores com status PENDENTE podem solicitar análise.");
        }

        if (perfil.getUsuario() == null || !perfil.getUsuario().isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O e-mail da sua conta precisa ser verificado antes de solicitar análise.");
        }

        notificarAdminNovoMentor(perfil);
        LOGGER.info("Solicitação de análise disparada manualmente para o mentor ID: {}", perfil.getId());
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
        return atualizarStatusMentor(mentorId, dto, this.adminEmail);
    }

    @Transactional
    public PerfilMentorRespostaDTO atualizarStatusMentor(Long mentorId, AtualizarStatusMentorDTO dto, String emailSolicitante) {
        if (emailSolicitante == null || !adminEmail.equalsIgnoreCase(emailSolicitante.trim())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado: apenas o administrador do Farol pode alterar o status de mentores.");
        }

        PerfilMentor perfil = perfilMentorRepository.findById(mentorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil de mentor não encontrado."));

        perfil.setStatus(dto.getStatus());
        if (dto.getStatus() == StatusMentor.REJEITADO) {
            perfil.setMotivoRejeicao(dto.getMotivoRejeicao() != null ? dto.getMotivoRejeicao().trim() : null);
        } else {
            perfil.setMotivoRejeicao(null);
        }

        PerfilMentor salvo = perfilMentorRepository.save(perfil);

        if (tokenAprovacaoMentorRepository != null) {
            tokenAprovacaoMentorRepository.invalidarAtivosDoMentor(mentorId, LocalDateTime.now());
        }

        // Notifica o candidato por e-mail sobre a decisão tomada
        if (emailService != null && perfil.getUsuario() != null) {
            String emailDestino = perfil.getUsuario().getEmail();
            String nomeDestino = perfil.getUsuario().getNome();
            if (dto.getStatus() == StatusMentor.APROVADO) {
                emailService.enviarNotificacaoMentorAprovado(emailDestino, nomeDestino);
            } else if (dto.getStatus() == StatusMentor.REJEITADO) {
                emailService.enviarNotificacaoMentorRejeitado(emailDestino, nomeDestino, dto.getMotivoRejeicao());
            }
        }

        return new PerfilMentorRespostaDTO(salvo);
    }

    private static String gerarTokenSeguro() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String calcularSha256(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 não disponível", e);
        }
    }
}
