package com.farol.farol_backend;

import com.farol.farol_backend.service.email.GmailSmtpEmailService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GmailSmtpEmailServiceTest {

    private JavaMailSender mailSender;
    private GmailSmtpEmailService emailService;
    private final String remetente = "no-reply@farol.app";

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        emailService = new GmailSmtpEmailService(mailSender, remetente);
    }

    @Test
    @DisplayName("Gera e envia e-mail de código de confirmação formatado com sucesso")
    void enviarCodigoVerificacaoComSucesso() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService.enviarCodigoVerificacao("aluno@teste.com", "Navegante Aluno", "654321", 10);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(captor.capture());

        MimeMessage sentMessage = captor.getValue();
        assertNotNull(sentMessage);
        assertEquals("Farol — Seu código de confirmação: 654321", sentMessage.getSubject());
        assertNotNull(sentMessage.getAllRecipients());
        assertEquals("aluno@teste.com", sentMessage.getAllRecipients()[0].toString());
    }

    @Test
    @DisplayName("Gera e envia e-mail de recuperação de senha formatado com sucesso")
    void enviarLinkRecuperacaoSenhaComSucesso() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        emailService.enviarLinkRecuperacaoSenha("aluno@teste.com", "Navegante Aluno", "https://farol.app/redefinir-senha?token=abc", 2);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(captor.capture());

        MimeMessage sentMessage = captor.getValue();
        assertNotNull(sentMessage);
        assertEquals("Recuperação de senha — Farol", sentMessage.getSubject());
        assertEquals("aluno@teste.com", sentMessage.getAllRecipients()[0].toString());
    }

    @Test
    @DisplayName("Quando JavaMailSender lança exceção de conexão/envio, propaga IllegalStateException")
    void quandoJavaMailSenderFalha_LancaIllegalStateException() {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailSendException("Connection refused")).when(mailSender).send(any(MimeMessage.class));

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> emailService.enviarCodigoVerificacao("aluno@teste.com", "Aluno", "123456", 10)
        );

        assertEquals("Não foi possível enviar o e-mail transacional.", ex.getMessage());
        assertNotNull(ex.getCause());
        assertTrue(ex.getCause().getMessage().contains("Connection refused"));
    }
}
