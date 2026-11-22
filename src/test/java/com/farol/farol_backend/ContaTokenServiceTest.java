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
import jakarta.mail.BodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

class ContaTokenServiceTest {
    private static final String EMAIL = "aluno@test.invalid";
    private static final String REMETENTE = "no-reply@farol.local";
    private static final String FRONTEND_COM_BARRA = "http://localhost:5173/";
    private static final String LINK_ESPERADO = "http://localhost:5173/?verify=";

    private UsuarioRepository usuarios;
    private SecurityTokenRepository tokens;
    private JavaMailSender mailSender;
    private ContaTokenService service;
    private Usuario usuario;

    @BeforeEach void setup() {
        usuarios = mock(UsuarioRepository.class);
        tokens = mock(SecurityTokenRepository.class);
        mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new JavaMailSenderImpl().createMimeMessage());
        service = new ContaTokenService(usuarios, tokens, mailSender,
                mock(PasswordEncoder.class), FRONTEND_COM_BARRA, REMETENTE);
        usuario = novoUsuario(false);
    }

    @Test void verificacaoInicialGeraTextoSimplesEHtmlComOMesmoTokenPersistido() throws Exception {
        service.enviarVerificacaoInicial(usuario);

        ArgumentCaptor<MimeMessage> mensagem = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(mensagem.capture());
        MimeMessage enviada = mensagem.getValue();
        enviada.saveChanges();

        assertEquals(REMETENTE, enviada.getFrom()[0].toString());
        assertEquals(EMAIL, enviada.getAllRecipients()[0].toString());
        assertEquals("Confirme seu e-mail no Farol", enviada.getSubject());

        String texto = conteudo(enviada, "text/plain");
        String html = conteudo(enviada, "text/html");
        assertNotNull(texto, "a mensagem deve ter alternativa em texto simples");
        assertNotNull(html, "a mensagem deve ter alternativa em HTML");

        String token = extrairToken(texto);
        assertTrue(texto.contains(LINK_ESPERADO + token));
        assertTrue(html.contains("href='" + LINK_ESPERADO + token + "'"));
        assertTrue(html.contains(LINK_ESPERADO + token), "o HTML deve repetir o link como fallback");
        assertTrue(texto.contains("expira em 24 horas"));

        ArgumentCaptor<SecurityToken> registro = ArgumentCaptor.forClass(SecurityToken.class);
        verify(tokens).save(registro.capture());
        SecurityToken salvo = registro.getValue();
        assertSame(usuario, salvo.getUsuario());
        assertEquals(SecurityTokenTipo.VERIFICACAO_EMAIL, salvo.getTipo());
        assertEquals(hash(token), salvo.getTokenHash());
        assertEquals(Duration.ofHours(24),
                Duration.between(salvo.getCriadoEm(), salvo.getExpiraEm()));
    }

    @Test void reenvioUsaContaExistenteNormalizaEmailENaoCriaOutraConta() throws Exception {
        when(usuarios.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(usuario));
        when(tokens.countByUsuario_IdAndCriadoEmAfter(anyLong(), any(LocalDateTime.class))).thenReturn(0L);

        service.reenviarVerificacao("  " + EMAIL.toUpperCase(Locale.ROOT) + "  ");

        verify(usuarios).findByEmailIgnoreCase(EMAIL);
        verify(tokens).invalidarAtivos(anyLong(), eq(SecurityTokenTipo.VERIFICACAO_EMAIL),
                any(LocalDateTime.class));
        verify(tokens).save(any(SecurityToken.class));
        verify(mailSender).send(any(MimeMessage.class));
        verify(usuarios, never()).save(any());
    }

    @Test void reenvioNaoGeraTokenParaContaJaVerificada() {
        usuario.setEmailVerificado(true);
        when(usuarios.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(usuario));

        service.reenviarVerificacao(EMAIL);

        verify(tokens, never()).save(any());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test void reenvioRespeitaLimiteDeSolicitacoesPorHora() {
        when(usuarios.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(usuario));
        when(tokens.countByUsuario_IdAndCriadoEmAfter(anyLong(), any(LocalDateTime.class))).thenReturn(5L);

        service.reenviarVerificacao(EMAIL);

        verify(tokens, never()).save(any());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test void falhaNoEnvioDeterminaRollbackDaTransacaoQuePersistiuOToken() {
        doThrow(new MailSendException("SMTP indisponível")).when(mailSender).send(any(MimeMessage.class));
        when(tokens.save(any(SecurityToken.class))).thenAnswer(inv -> inv.getArgument(0));

        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        TransactionStatus status = mock(TransactionStatus.class);
        when(txManager.getTransaction(any())).thenReturn(status);

        ProxyFactory proxyFactory = new ProxyFactory(service);
        proxyFactory.setProxyTargetClass(true);
        proxyFactory.addAdvice(new TransactionInterceptor(txManager,
                new AnnotationTransactionAttributeSource()));
        ContaTokenService transacional = (ContaTokenService) proxyFactory.getProxy();

        assertThrows(MailSendException.class, () -> transacional.enviarVerificacaoInicial(usuario));

        verify(tokens).save(any(SecurityToken.class));
        verify(txManager).getTransaction(any());
        verify(txManager).rollback(status);
        verify(txManager, never()).commit(any());
    }

    private static Usuario novoUsuario(boolean verificado) {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 7L);
        usuario.setNome("Aluno");
        usuario.setEmail(EMAIL);
        usuario.setEmailVerificado(verificado);
        return usuario;
    }

    private static String conteudo(MimeMessage mensagem, String tipo) throws Exception {
        return procurar((MimeMultipart) mensagem.getContent(), tipo);
    }

    private static String procurar(MimeMultipart multipart, String tipo) throws Exception {
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart parte = multipart.getBodyPart(i);
            if (parte.isMimeType(tipo)) {
                return parte.getContent().toString();
            }
            if (parte.isMimeType("multipart/*")) {
                String encontrado = procurar((MimeMultipart) parte.getContent(), tipo);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }

    private static String extrairToken(String texto) {
        Matcher correspondencia = Pattern.compile("verify=([A-Za-z0-9_-]+)").matcher(texto);
        assertTrue(correspondencia.find(), "link de verificação não encontrado no e-mail");
        return correspondencia.group(1);
    }

    private static String hash(String token) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    }
}
