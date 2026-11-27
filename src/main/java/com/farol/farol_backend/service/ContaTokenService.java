package com.farol.farol_backend.service;

import com.farol.farol_backend.event.UsuarioEmailVerificadoEvent;
import com.farol.farol_backend.model.SecurityToken;
import com.farol.farol_backend.model.SecurityTokenTipo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.SecurityTokenRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.email.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class ContaTokenService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ContaTokenService.class);

    public static final int LIMITE_SOLICITACOES_POR_HORA = 5;
    public static final int INTERVALO_MINIMO_REENVIO_SEGUNDOS = 60;
    public static final int VALIDADE_CODIGO_MINUTOS = 10;
    public static final int LIMITE_TENTATIVAS_INCORRETAS = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final SecurityTokenRepository tokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final String frontendUrl;
    private final String hmacSecret;
    private final ApplicationEventPublisher eventPublisher;

    public ContaTokenService(UsuarioRepository usuarioRepository,
                             SecurityTokenRepository tokenRepository,
                             EmailService emailService,
                             PasswordEncoder passwordEncoder,
                             @Value("${farol.frontend-url}") String frontendUrl,
                             @Value("${farol.security.hmac-secret:}") String hmacSecret) {
        this(usuarioRepository, tokenRepository, emailService, passwordEncoder, frontendUrl, hmacSecret, null);
    }

    @Autowired
    public ContaTokenService(UsuarioRepository usuarioRepository,
                             SecurityTokenRepository tokenRepository,
                             EmailService emailService,
                             PasswordEncoder passwordEncoder,
                             @Value("${farol.frontend-url}") String frontendUrl,
                             @Value("${farol.security.hmac-secret:}") String hmacSecret,
                             ApplicationEventPublisher eventPublisher) {
        if (hmacSecret == null || hmacSecret.trim().isEmpty()) {
            throw new IllegalStateException(
                    "A variável de ambiente HMAC_SECRET é obrigatória e não foi configurada. Configure HMAC_SECRET antes de iniciar a aplicação.");
        }
        if (hmacSecret.trim().length() < 32) {
            throw new IllegalStateException(
                    "A chave HMAC_SECRET deve conter no mínimo 32 caracteres (256 bits) para garantir segurança criptográfica adequada.");
        }
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.frontendUrl = frontendUrl.replaceAll("/$", "");
        this.hmacSecret = hmacSecret.trim();
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void enviarCodigoVerificacao(Usuario usuario) {
        // Bloqueia a linha do usuário para serializar todas as operações de token desta conta
        Usuario usuarioBloqueado = usuarioRepository.findByIdForUpdate(usuario.getId())
                .orElse(usuario);

        LocalDateTime agora = LocalDateTime.now();

        // 1. Valida intervalo mínimo de 60 segundos
        Optional<SecurityToken> ultimo = tokenRepository.findFirstByUsuarioIdAndTipoOrderByCriadoEmDesc(
                usuarioBloqueado.getId(), SecurityTokenTipo.VERIFICACAO_EMAIL);
        if (ultimo.isPresent()) {
            LocalDateTime proximoPermitido = ultimo.get().getCriadoEm().plusSeconds(INTERVALO_MINIMO_REENVIO_SEGUNDOS);
            if (agora.isBefore(proximoPermitido)) {
                long segundosRestantes = Math.max(1, Duration.between(agora, proximoPermitido).getSeconds());
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Aguarde " + segundosRestantes + " segundo(s) antes de solicitar um novo código.");
            }
        }

        // 2. Valida limite de 5 envios por hora
        long enviosNaUltimaHora = tokenRepository.countByUsuario_IdAndTipoAndCriadoEmAfter(
                usuarioBloqueado.getId(), SecurityTokenTipo.VERIFICACAO_EMAIL, agora.minusHours(1));
        if (enviosNaUltimaHora >= LIMITE_SOLICITACOES_POR_HORA) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Limite de 5 solicitações por hora atingido. Tente novamente mais tarde.");
        }

        // 3. Invalida tokens anteriores ativos
        tokenRepository.invalidarAtivos(usuarioBloqueado.getId(), SecurityTokenTipo.VERIFICACAO_EMAIL, agora);

        // 4. Gera código numérico de 6 dígitos com SecureRandom
        String codigo = String.format("%06d", RANDOM.nextInt(1_000_000));

        // 5. Calcula HMAC-SHA256 associando ao usuário
        String hash = calcularHmac(usuarioBloqueado.getId(), codigo);

        // 6. Salva no banco de dados com validade de 10 minutos
        SecurityToken token = new SecurityToken(
                usuarioBloqueado,
                hash,
                SecurityTokenTipo.VERIFICACAO_EMAIL,
                agora,
                agora.plusMinutes(VALIDADE_CODIGO_MINUTOS)
        );
        tokenRepository.save(token);

        // 7. Envia via EmailService
        emailService.enviarCodigoVerificacao(usuarioBloqueado.getEmail(), usuarioBloqueado.getNome(), codigo, VALIDADE_CODIGO_MINUTOS);
    }

    @Transactional
    public void reenviarCodigo(String email) {
        String emailNorm = normalizarEmail(email);
        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmailForUpdate(emailNorm);
        if (usuarioOpt.isPresent()) {
            Usuario usuario = usuarioOpt.get();
            if (!usuario.isEmailVerificado()) {
                enviarCodigoVerificacao(usuario);
            }
        }
    }

    @Transactional
    public void verificarCodigo(String email, String codigo) {
        if (email == null || email.isBlank() || codigo == null || !codigo.trim().matches("^\\d{6}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um e-mail e um código numérico de 6 dígitos válidos.");
        }

        String emailNorm = normalizarEmail(email);
        Usuario usuario = usuarioRepository.findByEmailForUpdate(emailNorm)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código de verificação inválido ou expirado."));

        if (usuario.isEmailVerificado()) {
            return;
        }

        LocalDateTime agora = LocalDateTime.now();

        // Localiza token ativo bloqueando a linha para controle seguro de concorrência
        SecurityToken token = tokenRepository.findFirstByUsuarioIdAndTipoAndUsadoEmIsNullAndExpiraEmAfter(
                        usuario.getId(), SecurityTokenTipo.VERIFICACAO_EMAIL, agora)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código de verificação inválido ou expirado."));

        // Se já esgotou as tentativas permitidas
        if (token.getTentativas() >= LIMITE_TENTATIVAS_INCORRETAS) {
            token.setUsadoEm(agora);
            tokenRepository.save(token);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código bloqueado por excesso de tentativas incorretas. Solicite um novo código.");
        }

        String hmacEsperado = calcularHmac(usuario.getId(), codigo.trim());

        // Comparação segura em tempo constante contra ataques de timing
        boolean confere = MessageDigest.isEqual(
                token.getTokenHash().getBytes(StandardCharsets.UTF_8),
                hmacEsperado.getBytes(StandardCharsets.UTF_8)
        );

        if (!confere) {
            token.incrementarTentativas();
            int restantes = LIMITE_TENTATIVAS_INCORRETAS - token.getTentativas();
            if (restantes <= 0) {
                token.setUsadoEm(agora);
            }
            tokenRepository.save(token);

            if (restantes <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código bloqueado por excesso de tentativas incorretas. Solicite um novo código.");
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código incorreto. Você tem mais " + restantes + " tentativa(s).");
        }

        // Código correto: marca como usado e confirma o e-mail do usuário
        token.setUsadoEm(agora);
        tokenRepository.save(token);

        usuario.setEmailVerificado(true);
        usuarioRepository.save(usuario);
        LOGGER.info("E-mail verificado com sucesso para a conta ID: {}", usuario.getId());
        if (eventPublisher != null) {
            eventPublisher.publishEvent(new UsuarioEmailVerificadoEvent(usuario.getId()));
        }
    }

    // Métodos para compatibilidade com fluxo inicial
    @Transactional
    public void enviarVerificacaoInicial(Usuario usuario) {
        enviarCodigoVerificacao(usuario);
    }

    @Transactional
    public void reenviarVerificacao(String email) {
        reenviarCodigo(email);
    }

    // Suporte legado para confirmação por link de 32 bytes (caso haja links em trânsito)
    @Transactional
    public void verificarEmail(String token) {
        LocalDateTime agora = LocalDateTime.now();
        SecurityToken registro = buscarTokenLegado(token, SecurityTokenTipo.VERIFICACAO_EMAIL, agora);
        registro.setUsadoEm(agora);
        Usuario usuario = registro.getUsuario();
        usuario.setEmailVerificado(true);
        usuarioRepository.save(usuario);
        tokenRepository.save(registro);
        if (eventPublisher != null) {
            eventPublisher.publishEvent(new UsuarioEmailVerificadoEvent(usuario.getId()));
        }
    }

    @Transactional
    public void solicitarRecuperacao(String email) {
        String emailNorm = normalizarEmail(email);
        usuarioRepository.findByEmailForUpdate(emailNorm)
                .filter(this::dentroDoLimiteRecuperacao)
                .ifPresent(usuario -> {
                    LocalDateTime agora = LocalDateTime.now();
                    tokenRepository.invalidarAtivos(usuario.getId(), SecurityTokenTipo.RECUPERACAO_SENHA, agora);

                    byte[] bytes = new byte[32];
                    RANDOM.nextBytes(bytes);
                    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                    tokenRepository.save(new SecurityToken(usuario, hashSha256(token), SecurityTokenTipo.RECUPERACAO_SENHA, agora,
                            agora.plusHours(1)));

                    String link = frontendUrl + "/?reset=" + token;
                    emailService.enviarLinkRecuperacaoSenha(usuario.getEmail(), usuario.getNome(), link, 1);
                });
    }

    @Transactional
    public void redefinirSenha(String token, String novaSenha) {
        LocalDateTime agora = LocalDateTime.now();
        SecurityToken registro = buscarTokenLegado(token, SecurityTokenTipo.RECUPERACAO_SENHA, agora);
        Usuario usuario = registro.getUsuario();
        usuarioRepository.findByIdForUpdate(usuario.getId());
        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuario.setVersaoSeguranca(usuario.getVersaoSeguranca() + 1);
        registro.setUsadoEm(agora);
        tokenRepository.save(registro);
        usuarioRepository.save(usuario);
        tokenRepository.invalidarTodosAtivos(usuario.getId(), agora);
    }

    private boolean dentroDoLimiteRecuperacao(Usuario usuario) {
        return tokenRepository.countByUsuario_IdAndTipoAndCriadoEmAfter(
                usuario.getId(), SecurityTokenTipo.RECUPERACAO_SENHA, LocalDateTime.now().minusHours(1)) < LIMITE_SOLICITACOES_POR_HORA;
    }

    private String calcularHmac(Long usuarioId, String codigo) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            hmac.init(secretKey);
            String payload = usuarioId + ":" + codigo;
            byte[] rawHmac = hmac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(rawHmac);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Falha ao calcular HMAC do código de segurança", e);
        }
    }

    private SecurityToken buscarTokenLegado(String token, SecurityTokenTipo tipo, LocalDateTime agora) {
        if (token == null || token.isBlank()) throw tokenInvalido();
        return tokenRepository.findFirstByTokenHashAndTipoAndUsadoEmIsNullAndExpiraEmAfter(
                        hashSha256(token), tipo, agora)
                .orElseThrow(this::tokenInvalido);
    }

    private ResponseStatusException tokenInvalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "O código ou link é inválido, expirou ou já foi utilizado.");
    }

    private static String hashSha256(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 não está disponível", e);
        }
    }

    private static String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
