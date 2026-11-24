package com.farol.farol_backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.farol.farol_backend.model.SecurityToken;
import com.farol.farol_backend.model.SecurityTokenTipo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.SecurityTokenRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.ContaTokenService;
import com.farol.farol_backend.service.email.EmailService;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class ContaTokenServiceTest {
    private static final String EMAIL = "aluno@test.invalid";
    private static final String FRONTEND_URL = "http://localhost:5173";
    private static final String HMAC_SECRET = "TestHmacSecretKey12345678901234567890";

    private UsuarioRepository usuarios;
    private SecurityTokenRepository tokens;
    private EmailService emailService;
    private PasswordEncoder passwordEncoder;
    private ContaTokenService service;
    private Usuario usuario;

    @BeforeEach
    void setup() {
        usuarios = mock(UsuarioRepository.class);
        tokens = mock(SecurityTokenRepository.class);
        emailService = mock(EmailService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new ContaTokenService(usuarios, tokens, emailService, passwordEncoder, FRONTEND_URL, HMAC_SECRET);
        usuario = novoUsuario(false);
        when(usuarios.findByIdForUpdate(anyLong())).thenAnswer(inv -> Optional.of(usuario));
        when(usuarios.findByEmailForUpdate(anyString())).thenAnswer(inv -> Optional.of(usuario));
    }

    @Test
    void construtorFalhaComMensagemClaraSeHmacSecretForVazio() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                new ContaTokenService(usuarios, tokens, emailService, passwordEncoder, FRONTEND_URL, ""));
        assertTrue(ex.getMessage().contains("HMAC_SECRET é obrigatória"));
    }

    @Test
    void construtorFalhaComMensagemClaraSeHmacSecretForMenorQue32Caracteres() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                new ContaTokenService(usuarios, tokens, emailService, passwordEncoder, FRONTEND_URL, "chave-curta-de-16"));
        assertTrue(ex.getMessage().contains("no mínimo 32 caracteres"));
    }

    @Test
    void enviarCodigoVerificacaoGeraCodigo6DigitosPersisteHmacEEnviaEmail() {
        when(tokens.findFirstByUsuarioIdAndTipoOrderByCriadoEmDesc(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL)))
                .thenReturn(Optional.empty());
        when(tokens.countByUsuario_IdAndTipoAndCriadoEmAfter(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL), any(LocalDateTime.class)))
                .thenReturn(0L);

        service.enviarCodigoVerificacao(usuario);

        // Invalida tokens anteriores
        verify(tokens).invalidarAtivos(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL), any(LocalDateTime.class));

        // Captura e-mail enviado
        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).enviarCodigoVerificacao(eq(EMAIL), eq("Aluno"), codigoCaptor.capture(), eq(10));
        String codigoGerado = codigoCaptor.getValue();
        assertNotNull(codigoGerado);
        assertTrue(codigoGerado.matches("^\\d{6}$"), "O código deve ser numérico com 6 dígitos");

        // Captura token persistido
        ArgumentCaptor<SecurityToken> tokenCaptor = ArgumentCaptor.forClass(SecurityToken.class);
        verify(tokens).save(tokenCaptor.capture());
        SecurityToken salvo = tokenCaptor.getValue();

        assertSame(usuario, salvo.getUsuario());
        assertEquals(SecurityTokenTipo.VERIFICACAO_EMAIL, salvo.getTipo());
        assertEquals(0, salvo.getTentativas());
        assertEquals(calcularHmacEsperado(usuario.getId(), codigoGerado), salvo.getTokenHash());
        assertEquals(Duration.ofMinutes(10), Duration.between(salvo.getCriadoEm(), salvo.getExpiraEm()));
    }

    @Test
    void enviarCodigoVerificacaoRespeitaCooldownDe60Segundos() {
        LocalDateTime agora = LocalDateTime.now();
        SecurityToken tokenRecente = new SecurityToken(usuario, "hash", SecurityTokenTipo.VERIFICACAO_EMAIL, agora.minusSeconds(30), agora.plusMinutes(9));

        when(tokens.findFirstByUsuarioIdAndTipoOrderByCriadoEmDesc(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL)))
                .thenReturn(Optional.of(tokenRecente));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.enviarCodigoVerificacao(usuario));
        assertTrue(ex.getMessage().contains("segundo(s) antes de solicitar um novo código"));
        verify(tokens, never()).save(any());
        verify(emailService, never()).enviarCodigoVerificacao(any(), any(), any(), anyInt());
    }

    @Test
    void enviarCodigoVerificacaoRespeitaLimiteDe5PorHora() {
        when(tokens.findFirstByUsuarioIdAndTipoOrderByCriadoEmDesc(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL)))
                .thenReturn(Optional.empty());
        when(tokens.countByUsuario_IdAndTipoAndCriadoEmAfter(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL), any(LocalDateTime.class)))
                .thenReturn(5L);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.enviarCodigoVerificacao(usuario));
        assertTrue(ex.getMessage().contains("Limite de 5 solicitações por hora atingido"));
        verify(tokens, never()).save(any());
    }

    @Test
    void verificarCodigoSucessoMarcaEmailVerificadoETokenUsado() {
        String codigo = "123456";
        String hash = calcularHmacEsperado(usuario.getId(), codigo);
        LocalDateTime agora = LocalDateTime.now();
        SecurityToken token = new SecurityToken(usuario, hash, SecurityTokenTipo.VERIFICACAO_EMAIL, agora.minusMinutes(1), agora.plusMinutes(9));

        when(usuarios.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(usuario));
        when(tokens.findFirstByUsuarioIdAndTipoAndUsadoEmIsNullAndExpiraEmAfter(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL), any(LocalDateTime.class)))
                .thenReturn(Optional.of(token));

        service.verificarCodigo(EMAIL, codigo);

        assertTrue(usuario.isEmailVerificado());
        assertNotNull(token.getUsadoEm());
        verify(usuarios).save(usuario);
        verify(tokens).save(token);
    }

    @Test
    void verificarCodigoIncorretoIncrementaTentativasERejeita() {
        String codigoCorreto = "123456";
        String codigoIncorreto = "654321";
        String hash = calcularHmacEsperado(usuario.getId(), codigoCorreto);
        LocalDateTime agora = LocalDateTime.now();
        SecurityToken token = new SecurityToken(usuario, hash, SecurityTokenTipo.VERIFICACAO_EMAIL, agora.minusMinutes(1), agora.plusMinutes(9));
        token.setTentativas(2);

        when(usuarios.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(usuario));
        when(tokens.findFirstByUsuarioIdAndTipoAndUsadoEmIsNullAndExpiraEmAfter(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL), any(LocalDateTime.class)))
                .thenReturn(Optional.of(token));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.verificarCodigo(EMAIL, codigoIncorreto));
        assertTrue(ex.getMessage().contains("Código incorreto. Você tem mais 2 tentativa(s)"));
        assertEquals(3, token.getTentativas());
        assertFalse(usuario.isEmailVerificado());
        verify(tokens).save(token);
        verify(usuarios, never()).save(usuario);
    }

    @Test
    void verificarCodigoAtinge5TentativasBloqueiaToken() {
        String codigoCorreto = "123456";
        String codigoIncorreto = "654321";
        String hash = calcularHmacEsperado(usuario.getId(), codigoCorreto);
        LocalDateTime agora = LocalDateTime.now();
        SecurityToken token = new SecurityToken(usuario, hash, SecurityTokenTipo.VERIFICACAO_EMAIL, agora.minusMinutes(1), agora.plusMinutes(9));
        token.setTentativas(4);

        when(usuarios.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(usuario));
        when(tokens.findFirstByUsuarioIdAndTipoAndUsadoEmIsNullAndExpiraEmAfter(eq(usuario.getId()), eq(SecurityTokenTipo.VERIFICACAO_EMAIL), any(LocalDateTime.class)))
                .thenReturn(Optional.of(token));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.verificarCodigo(EMAIL, codigoIncorreto));
        assertTrue(ex.getMessage().contains("Código bloqueado por excesso de tentativas"));
        assertEquals(5, token.getTentativas());
        assertNotNull(token.getUsadoEm());
        assertFalse(usuario.isEmailVerificado());
        verify(tokens).save(token);
    }

    @Test
    void reenviarCodigoNaoFazNadaSeContaJaVerificada() {
        usuario.setEmailVerificado(true);
        when(usuarios.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(usuario));

        service.reenviarCodigo(EMAIL);

        verify(tokens, never()).save(any());
        verify(emailService, never()).enviarCodigoVerificacao(any(), any(), any(), anyInt());
    }

    private static Usuario novoUsuario(boolean verificado) {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 7L);
        usuario.setNome("Aluno");
        usuario.setEmail(EMAIL);
        usuario.setEmailVerificado(verificado);
        return usuario;
    }

    private static String calcularHmacEsperado(Long usuarioId, String codigo) {
        try {
            String mensagem = usuarioId + ":" + codigo;
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(HMAC_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] rawHmac = mac.doFinal(mensagem.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(rawHmac);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException(e);
        }
    }
}
