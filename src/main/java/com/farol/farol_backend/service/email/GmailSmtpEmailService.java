package com.farol.farol_backend.service.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class GmailSmtpEmailService implements EmailService {

    private static final Logger LOGGER = LoggerFactory.getLogger(GmailSmtpEmailService.class);

    private final JavaMailSender mailSender;
    private final String remetente;

    public GmailSmtpEmailService(JavaMailSender mailSender,
                                 @Value("${spring.mail.from:no-reply@farol.local}") String remetente) {
        this.mailSender = mailSender;
        this.remetente = remetente;
    }

    @Override
    public void enviarCodigoVerificacao(String destinatario, String nome, String codigo, int validadeMinutos) {
        String assunto = "Farol — Seu código de confirmação: " + codigo;

        String texto = String.format(
                "Olá, %s!\n\n" +
                "Seu código de confirmação do Farol é: %s\n\n" +
                "Este código é válido por %d minutos.\n\n" +
                "Por segurança, nunca compartilhe este código com ninguém. " +
                "Se você não solicitou este cadastro, ignore esta mensagem.\n\n" +
                "Farol — Que ilumina o seu caminho!",
                nome != null ? nome : "navegante",
                codigo,
                validadeMinutos
        );

        String html = String.format(
                "<div style=\"font-family: 'Segoe UI', Arial, sans-serif; max-width: 580px; margin: 0 auto; background-color: #0b1426; color: #ffffff; border-radius: 16px; padding: 32px; border: 1px solid #26395c;\">" +
                "  <div style=\"text-align: center; margin-bottom: 24px;\">" +
                "    <div style=\"display: inline-block; width: 48px; height: 48px; line-height: 48px; border-radius: 12px; background-color: #315cf5; font-size: 24px;\">🗼</div>" +
                "    <h1 style=\"font-size: 22px; margin-top: 12px; font-weight: 800; color: #ffffff;\">Farol</h1>" +
                "    <p style=\"font-size: 13px; color: #94a3b8; margin: 0;\">Que ilumina o seu caminho</p>" +
                "  </div>" +
                "  <div style=\"background-color: #12203e; border-radius: 12px; padding: 24px; border: 1px solid #1e355b;\">" +
                "    <h2 style=\"font-size: 18px; margin-top: 0; color: #ffffff;\">Confirmação de e-mail</h2>" +
                "    <p style=\"font-size: 14px; color: #cbd5e1; line-height: 1.6;\">" +
                "      Olá, <strong style=\"color: #ffffff;\">%s</strong>! Use o código numérico abaixo para confirmar seu endereço de e-mail e ativar sua conta no Farol:" +
                "    </p>" +
                "    <div style=\"text-align: center; margin: 28px 0;\">" +
                "      <div style=\"display: inline-block; letter-spacing: 8px; font-size: 36px; font-weight: 800; color: #101827; background-color: #ffdf36; padding: 14px 28px; border-radius: 12px;\">" +
                "        %s" +
                "      </div>" +
                "    </div>" +
                "    <p style=\"font-size: 13px; color: #94a3b8; text-align: center; margin: 0;\">" +
                "      ⏱️ Este código expira em <strong>%d minutos</strong> e é de uso único." +
                "    </p>" +
                "  </div>" +
                "  <div style=\"margin-top: 24px; padding: 16px; background-color: rgba(239, 68, 68, 0.08); border: 1px solid rgba(239, 68, 68, 0.2); border-radius: 10px;\">" +
                "    <p style=\"font-size: 12px; color: #fca5a5; margin: 0;\">" +
                "      🛡️ <strong>Aviso de segurança:</strong> A equipe do Farol nunca pedirá seu código por telefone ou redes sociais. Não compartilhe este código." +
                "    </p>" +
                "  </div>" +
                "  <p style=\"font-size: 11px; color: #64748b; text-align: center; margin-top: 24px;\">" +
                "    Se você não realizou este cadastro, pode descartar este e-mail tranquilamente." +
                "  </p>" +
                "</div>",
                nome != null ? nome : "navegante",
                codigo,
                validadeMinutos
        );

        enviar(destinatario, assunto, texto, html);
    }

    @Override
    public void enviarLinkRecuperacaoSenha(String destinatario, String nome, String link, int validadeHoras) {
        String assunto = "Recuperação de senha — Farol";
        String texto = String.format(
                "Olá, %s!\n\n" +
                "Recebemos uma solicitação para redefinir a senha da sua conta Farol.\n\n" +
                "Acesse o link abaixo para criar uma nova senha:\n%s\n\n" +
                "Este link expira em %d hora(s). Se você não solicitou, ignore esta mensagem.\n\n" +
                "Farol — Que ilumina o seu caminho!",
                nome != null ? nome : "navegante",
                link,
                validadeHoras
        );

        String html = String.format(
                "<div style=\"font-family: 'Segoe UI', Arial, sans-serif; max-width: 580px; margin: 0 auto; background-color: #0b1426; color: #ffffff; border-radius: 16px; padding: 32px; border: 1px solid #26395c;\">" +
                "  <div style=\"text-align: center; margin-bottom: 24px;\">" +
                "    <div style=\"display: inline-block; width: 48px; height: 48px; line-height: 48px; border-radius: 12px; background-color: #315cf5; font-size: 24px;\">🗼</div>" +
                "    <h1 style=\"font-size: 22px; margin-top: 12px; font-weight: 800; color: #ffffff;\">Farol</h1>" +
                "  </div>" +
                "  <div style=\"background-color: #12203e; border-radius: 12px; padding: 24px; border: 1px solid #1e355b;\">" +
                "    <h2 style=\"font-size: 18px; margin-top: 0; color: #ffffff;\">Redefinição de senha</h2>" +
                "    <p style=\"font-size: 14px; color: #cbd5e1; line-height: 1.6;\">" +
                "      Olá, <strong style=\"color: #ffffff;\">%s</strong>! Recebemos uma solicitação para redefinir a senha da sua conta Farol. Clique no botão abaixo para escolher uma nova senha:" +
                "    </p>" +
                "    <div style=\"text-align: center; margin: 28px 0;\">" +
                "      <a href=\"%s\" style=\"display: inline-block; padding: 14px 28px; border-radius: 10px; background-color: #ffdf36; color: #101827; text-decoration: none; font-weight: 800; font-size: 14px;\">" +
                "        Redefinir minha senha →" +
                "      </a>" +
                "    </div>" +
                "    <p style=\"font-size: 12px; color: #94a3b8; text-align: center;\">" +
                "      Este link expira em %d hora(s). Se o botão não funcionar, acesse o link no navegador:<br/>" +
                "      <span style=\"color: #38bdf8; word-break: break-all;\">%s</span>" +
                "    </p>" +
                "  </div>" +
                "</div>",
                nome != null ? nome : "navegante",
                link,
                validadeHoras,
                link
        );

        enviar(destinatario, assunto, texto, html);
    }

    private void enviar(String destinatario, String assunto, String texto, String html) {
        try {
            MimeMessage mensagem = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensagem, true, StandardCharsets.UTF_8.name());
            helper.setFrom(remetente);
            helper.setTo(destinatario);
            helper.setSubject(assunto);
            helper.setText(texto, html);
            mailSender.send(mensagem);
            LOGGER.info("E-mail de segurança enviado com sucesso para: {}", destinatario);
        } catch (MessagingException | MailException erro) {
            LOGGER.error("Falha ao enviar e-mail de segurança para {}: {}", destinatario, erro.getMessage());
            throw new IllegalStateException("Não foi possível enviar o e-mail transacional.", erro);
        }
    }
}
