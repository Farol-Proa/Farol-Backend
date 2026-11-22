package com.farol.farol_backend.service;

import com.farol.farol_backend.model.SecurityToken;
import com.farol.farol_backend.model.SecurityTokenTipo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.SecurityTokenRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ContaTokenService {
    private static final int LIMITE_SOLICITACOES_POR_HORA = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final SecurityTokenRepository tokenRepository;
    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final String frontendUrl;
    private final String remetente;

    public ContaTokenService(UsuarioRepository usuarioRepository,
                             SecurityTokenRepository tokenRepository,
                             JavaMailSender mailSender,
                             PasswordEncoder passwordEncoder,
                             @Value("${farol.frontend-url}") String frontendUrl,
                             @Value("${spring.mail.from}") String remetente) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
        this.frontendUrl = frontendUrl.replaceAll("/$", "");
        this.remetente = remetente;
    }

    @Transactional
    public void enviarVerificacaoInicial(Usuario usuario) {
        emitirToken(usuario, SecurityTokenTipo.VERIFICACAO_EMAIL, 24,
                "Confirme seu e-mail no Farol", "verify");
    }

    @Transactional
    public void reenviarVerificacao(String email) {
        usuarioRepository.findByEmailIgnoreCase(normalizarEmail(email))
                .filter(usuario -> !usuario.isEmailVerificado())
                .filter(this::dentroDoLimite)
                .ifPresent(usuario -> emitirToken(usuario, SecurityTokenTipo.VERIFICACAO_EMAIL,
                        24, "Confirme seu e-mail no Farol", "verify"));
    }

    @Transactional
    public void solicitarRecuperacao(String email) {
        usuarioRepository.findByEmailIgnoreCase(normalizarEmail(email))
                .filter(this::dentroDoLimite)
                .ifPresent(usuario -> emitirToken(usuario, SecurityTokenTipo.RECUPERACAO_SENHA,
                        1, "Recuperação de senha — Farol", "reset"));
    }

    @Transactional
    public void verificarEmail(String token) {
        LocalDateTime agora = LocalDateTime.now();
        SecurityToken registro = buscarToken(token, SecurityTokenTipo.VERIFICACAO_EMAIL, agora);
        registro.setUsadoEm(agora);
        Usuario usuario = registro.getUsuario();
        usuario.setEmailVerificado(true);
        usuarioRepository.save(usuario);
        tokenRepository.save(registro);
    }

    @Transactional
    public void redefinirSenha(String token, String novaSenha) {
        LocalDateTime agora = LocalDateTime.now();
        SecurityToken registro = buscarToken(token, SecurityTokenTipo.RECUPERACAO_SENHA, agora);
        Usuario usuario = registro.getUsuario();
        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuario.setVersaoSeguranca(usuario.getVersaoSeguranca() + 1);
        usuarioRepository.save(usuario);
        tokenRepository.invalidarTodosAtivos(usuario.getId(), agora);
    }

    private boolean dentroDoLimite(Usuario usuario) {
        return tokenRepository.countByUsuario_IdAndCriadoEmAfter(
                usuario.getId(), LocalDateTime.now().minusHours(1)) < LIMITE_SOLICITACOES_POR_HORA;
    }

    private void emitirToken(Usuario usuario, SecurityTokenTipo tipo, int validadeHoras,
                             String assunto, String parametroUrl) {
        LocalDateTime agora = LocalDateTime.now();
        tokenRepository.invalidarAtivos(usuario.getId(), tipo, agora);

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenRepository.save(new SecurityToken(usuario, hash(token), tipo, agora,
                agora.plusHours(validadeHoras)));

        String link = frontendUrl + "/?" + parametroUrl + "=" + token;
        String corpo = tipo == SecurityTokenTipo.VERIFICACAO_EMAIL
                ? "Olá!\n\nConfirme seu endereço de e-mail para ativar sua conta Farol. "
                  + "Este link expira em 24 horas.\n\n" + link
                : "Olá!\n\nRecebemos uma solicitação para redefinir a senha da sua conta Farol.\n\n"
                  + "Use o link abaixo para criar uma nova senha. Se você não solicitou essa alteração, ignore este e-mail.\n\n"
                  + link + "\n\nEste link expira em 1 hora.";

        String botao = tipo == SecurityTokenTipo.VERIFICACAO_EMAIL
                ? "Verificar meu e-mail" : "Redefinir minha senha";
        String html = "<div style='font-family:Arial,sans-serif;line-height:1.6;color:#18243a'>"
                + "<p>Olá!</p><p>" + (tipo == SecurityTokenTipo.VERIFICACAO_EMAIL
                ? "Confirme seu endereço de e-mail para ativar sua conta no Farol. Este link expira em 24 horas."
                : "Recebemos uma solicitação para redefinir a senha da sua conta Farol. Se você não solicitou essa alteração, ignore este e-mail. Sua senha continuará a mesma. O link expira em 1 hora.")
                + "</p><p><a href='" + link + "' style='display:inline-block;padding:12px 20px;border-radius:8px;background:#f5d547;color:#332a16;text-decoration:none;font-weight:bold'>"
                + botao + "</a></p><p>Se o botão não funcionar, copie este endereço para o navegador:<br>"
                + link + "</p></div>";
        try {
            MimeMessage mensagem = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensagem, true, StandardCharsets.UTF_8.name());
            helper.setFrom(remetente);
            helper.setTo(usuario.getEmail());
            helper.setSubject(assunto);
            helper.setText(corpo, html);
            mailSender.send(mensagem);
        } catch (MessagingException erro) {
            throw new IllegalStateException("Não foi possível montar o e-mail de segurança.", erro);
        }
    }

    private SecurityToken buscarToken(String token, SecurityTokenTipo tipo, LocalDateTime agora) {
        if (token == null || token.isBlank()) throw tokenInvalido();
        return tokenRepository.findFirstByTokenHashAndTipoAndUsadoEmIsNullAndExpiraEmAfter(
                        hash(token), tipo, agora)
                .orElseThrow(this::tokenInvalido);
    }

    private ResponseStatusException tokenInvalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "O link é inválido, expirou ou já foi utilizado.");
    }

    private static String hash(String token) {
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
