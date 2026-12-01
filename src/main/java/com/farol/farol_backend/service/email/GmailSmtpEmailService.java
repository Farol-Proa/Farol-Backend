package com.farol.farol_backend.service.email;

import com.farol.farol_backend.model.PerfilMentor;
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
    private final String frontendUrl;

    public GmailSmtpEmailService(JavaMailSender mailSender,
                                 @Value("${spring.mail.from:no-reply@farol.local}") String remetente) {
        this(mailSender, remetente, "http://localhost:5173");
    }

    @org.springframework.beans.factory.annotation.Autowired
    public GmailSmtpEmailService(JavaMailSender mailSender,
                                 @Value("${spring.mail.from:no-reply@farol.local}") String remetente,
                                 @Value("${farol.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.mailSender = mailSender;
        this.remetente = remetente;
        this.frontendUrl = frontendUrl.replaceAll("/$", "");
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

    @Override
    public void enviarNotificacaoNovoMentorAdmin(String destinatarioAdmin, PerfilMentor perfil, String linkAprovar, String linkRejeitar) {
        String assunto = "[Farol] Novo cadastro de mentor aguardando aprovação";

        String nome = perfil.getUsuario() != null ? perfil.getUsuario().getNome() : "Candidato";
        String email = perfil.getUsuario() != null ? perfil.getUsuario().getEmail() : "Não informado";
        String cargo = perfil.getCargo() != null ? perfil.getCargo() : "Não informado";
        String area = perfil.getArea() != null ? perfil.getArea() : "Não informado";
        String linkedin = perfil.getLinkedin() != null ? perfil.getLinkedin() : "Não informado";
        String habilidades = perfil.getHabilidades() != null && !perfil.getHabilidades().isBlank() ? perfil.getHabilidades() : "Não informado";
        String bio = perfil.getBio() != null ? perfil.getBio() : "Não informado";
        String disponibilidade = perfil.getDisponibilidade() != null ? perfil.getDisponibilidade() : "Não informado";

        String texto = String.format(
                "[Farol] Novo cadastro de mentor aguardando aprovação\n\n" +
                "Um novo voluntário solicitou cadastro de mentor no Farol:\n\n" +
                "- Nome: %s\n" +
                "- E-mail: %s\n" +
                "- Cargo: %s\n" +
                "- Área: %s\n" +
                "- LinkedIn: %s\n" +
                "- Habilidades: %s\n" +
                "- Disponibilidade: %s\n" +
                "- Bio: %s\n\n" +
                "Para aprovar o mentor, acesse:\n%s\n\n" +
                "Para rejeitar o mentor, acesse:\n%s\n\n" +
                "Farol — Que ilumina o seu caminho!",
                nome, email, cargo, area, linkedin, habilidades, disponibilidade, bio,
                linkAprovar, linkRejeitar
        );

        String html = String.format(
                "<div style=\"font-family: 'Segoe UI', Arial, sans-serif; max-width: 620px; margin: 0 auto; background-color: #0b1426; color: #ffffff; border-radius: 16px; padding: 32px; border: 1px solid #26395c;\">" +
                "  <div style=\"text-align: center; margin-bottom: 24px;\">" +
                "    <div style=\"display: inline-block; width: 48px; height: 48px; line-height: 48px; border-radius: 12px; background-color: #315cf5; font-size: 24px;\">🗼</div>" +
                "    <h1 style=\"font-size: 22px; margin-top: 12px; font-weight: 800; color: #ffffff;\">Farol — Painel Administrativo</h1>" +
                "    <p style=\"font-size: 13px; color: #94a3b8; margin: 0;\">Novo cadastro de mentor voluntário recebido</p>" +
                "  </div>" +
                "  <div style=\"background-color: #12203e; border-radius: 12px; padding: 24px; border: 1px solid #1e355b;\">" +
                "    <h2 style=\"font-size: 18px; margin-top: 0; color: #ffdf36;\">Dados do Candidato a Mentor</h2>" +
                "    <table style=\"width: 100%%; border-collapse: collapse; margin-top: 16px; font-size: 14px;\">" +
                "      <tr><td style=\"padding: 8px 0; color: #94a3b8; width: 140px;\">Nome:</td><td style=\"padding: 8px 0; color: #ffffff; font-weight: 600;\">%s</td></tr>" +
                "      <tr><td style=\"padding: 8px 0; color: #94a3b8;\">E-mail:</td><td style=\"padding: 8px 0; color: #ffffff;\">%s</td></tr>" +
                "      <tr><td style=\"padding: 8px 0; color: #94a3b8;\">Cargo/Profissão:</td><td style=\"padding: 8px 0; color: #ffffff;\">%s</td></tr>" +
                "      <tr><td style=\"padding: 8px 0; color: #94a3b8;\">Área de atuação:</td><td style=\"padding: 8px 0; color: #ffffff;\">%s</td></tr>" +
                "      <tr><td style=\"padding: 8px 0; color: #94a3b8;\">LinkedIn:</td><td style=\"padding: 8px 0;\"><a href=\"%s\" style=\"color: #38bdf8; text-decoration: underline;\">%s</a></td></tr>" +
                "      <tr><td style=\"padding: 8px 0; color: #94a3b8;\">Habilidades:</td><td style=\"padding: 8px 0; color: #e2e8f0;\">%s</td></tr>" +
                "      <tr><td style=\"padding: 8px 0; color: #94a3b8;\">Disponibilidade:</td><td style=\"padding: 8px 0; color: #e2e8f0;\">%s</td></tr>" +
                "      <tr><td style=\"padding: 8px 0; color: #94a3b8; vertical-align: top;\">Biografia:</td><td style=\"padding: 8px 0; color: #cbd5e1; line-height: 1.5;\">%s</td></tr>" +
                "    </table>" +
                "    <div style=\"margin-top: 32px; padding-top: 20px; border-top: 1px solid #1e355b; text-align: center;\">" +
                "      <p style=\"font-size: 14px; font-weight: 600; color: #ffffff; margin-bottom: 16px;\">Selecione uma decisão para este cadastro:</p>" +
                "      <div style=\"display: inline-block; margin-right: 12px;\">" +
                "        <a href=\"%s\" style=\"display: inline-block; padding: 12px 24px; border-radius: 10px; background-color: #22c55e; color: #ffffff; text-decoration: none; font-weight: 800; font-size: 14px;\">" +
                "          ✓ Aprovar mentor" +
                "        </a>" +
                "      </div>" +
                "      <div style=\"display: inline-block;\">" +
                "        <a href=\"%s\" style=\"display: inline-block; padding: 12px 24px; border-radius: 10px; background-color: #ef4444; color: #ffffff; text-decoration: none; font-weight: 800; font-size: 14px;\">" +
                "          ✕ Rejeitar mentor" +
                "        </a>" +
                "      </div>" +
                "    </div>" +
                "    <p style=\"font-size: 12px; color: #94a3b8; text-align: center; margin-top: 20px;\">" +
                "      🔒 <em>Os botões acima direcionam para a página segura de confirmação do Farol. Nenhuma alteração de status é realizada diretamente pelo clique no e-mail.</em>" +
                "    </p>" +
                "  </div>" +
                "</div>",
                nome, email, cargo, area, linkedin, linkedin, habilidades, disponibilidade, bio,
                linkAprovar, linkRejeitar
        );

        enviar(destinatarioAdmin, assunto, texto, html);
    }

    @Override
    public void enviarNotificacaoMentorAprovado(String destinatario, String nome) {
        String assunto = "Farol — Parabéns! Seu cadastro de mentor foi aprovado";

        String linkLogin = frontendUrl + "/mentoria";

        String texto = String.format(
                "Olá, %s!\n\n" +
                "Temos uma ótima notícia: seu cadastro de mentor voluntário no Farol foi aprovado pela nossa equipe!\n\n" +
                "A partir de agora, seu painel de mentor está liberado para acompanhar alunos e compartilhar sua experiência profissional.\n\n" +
                "Entre com sua conta Farol e selecione Área do mentor em Mentoria:\n%s\n\n" +
                "Bem-vindo(a) à nossa rede de mentores!\n\n" +
                "Farol — Que ilumina o seu caminho!",
                nome != null ? nome : "mentor",
                linkLogin
        );

        String html = String.format(
                "<div style=\"font-family: 'Segoe UI', Arial, sans-serif; max-width: 580px; margin: 0 auto; background-color: #0b1426; color: #ffffff; border-radius: 16px; padding: 32px; border: 1px solid #26395c;\">" +
                "  <div style=\"text-align: center; margin-bottom: 24px;\">" +
                "    <div style=\"display: inline-block; width: 48px; height: 48px; line-height: 48px; border-radius: 12px; background-color: #22c55e; font-size: 24px;\">🎉</div>" +
                "    <h1 style=\"font-size: 22px; margin-top: 12px; font-weight: 800; color: #ffffff;\">Farol</h1>" +
                "    <p style=\"font-size: 13px; color: #94a3b8; margin: 0;\">Mentoria Voluntária</p>" +
                "  </div>" +
                "  <div style=\"background-color: #12203e; border-radius: 12px; padding: 24px; border: 1px solid #1e355b;\">" +
                "    <h2 style=\"font-size: 18px; margin-top: 0; color: #22c55e;\">Parabéns! Cadastro de mentor aprovado</h2>" +
                "    <p style=\"font-size: 14px; color: #cbd5e1; line-height: 1.6;\">" +
                "      Olá, <strong style=\"color: #ffffff;\">%s</strong>! Seu cadastro de mentor voluntário foi analisado e <strong>aprovado com sucesso</strong> pela equipe do Farol." +
                "    </p>" +
                "    <p style=\"font-size: 14px; color: #cbd5e1; line-height: 1.6;\">" +
                "      Seu painel exclusivo de mentoria já está liberado. Nele você poderá visualizar mentorados, gerenciar reuniões e ajudar pessoas a alcançarem seus objetivos." +
                "    </p>" +
                "    <div style=\"text-align: center; margin: 28px 0;\">" +
                "      <a href=\"%s\" style=\"display: inline-block; padding: 14px 28px; border-radius: 10px; background-color: #ffdf36; color: #101827; text-decoration: none; font-weight: 800; font-size: 14px;\">" +
                "        Acessar painel do mentor →" +
                "      </a>" +
                "    </div>" +
                "  </div>" +
                "  <p style=\"font-size: 12px; color: #64748b; text-align: center; margin-top: 24px;\">" +
                "    Obrigado por fazer a diferença compartilhando seu conhecimento!" +
                "  </p>" +
                "</div>",
                nome != null ? nome : "mentor",
                linkLogin
        );

        enviar(destinatario, assunto, texto, html);
    }

    @Override
    public void enviarNotificacaoMentorRejeitado(String destinatario, String nome, String motivoRejeicao) {
        String assunto = "Farol — Atualização sobre seu cadastro de mentor";

        StringBuilder texto = new StringBuilder();
        texto.append(String.format("Olá, %s!\n\n", nome != null ? nome : "candidato"));
        texto.append("Agradecemos imensamente seu interesse em ser mentor voluntário no Farol e sua disposição em compartilhar conhecimento.\n\n");
        texto.append("Após análise das informações do seu perfil, informamos que seu cadastro de mentor não foi aprovado neste momento.\n\n");
        if (motivoRejeicao != null && !motivoRejeicao.isBlank()) {
            texto.append(String.format("Motivo / Observações da equipe: %s\n\n", motivoRejeicao));
        }
        texto.append("Você continuará tendo acesso normalmente à sua conta de usuário no Farol.\n\n");
        texto.append("Farol — Que ilumina o seu caminho!");

        String blocoMotivoHtml = "";
        if (motivoRejeicao != null && !motivoRejeicao.isBlank()) {
            blocoMotivoHtml = String.format(
                    "<div style=\"margin-top: 16px; padding: 14px; background-color: rgba(255, 255, 255, 0.05); border-left: 3px solid #ffdf36; border-radius: 6px;\">" +
                    "  <p style=\"font-size: 13px; color: #94a3b8; margin: 0 0 6px 0; font-weight: 600;\">Observações da equipe:</p>" +
                    "  <p style=\"font-size: 13px; color: #e2e8f0; margin: 0; line-height: 1.5;\">%s</p>" +
                    "</div>",
                    motivoRejeicao
            );
        }

        String html = String.format(
                "<div style=\"font-family: 'Segoe UI', Arial, sans-serif; max-width: 580px; margin: 0 auto; background-color: #0b1426; color: #ffffff; border-radius: 16px; padding: 32px; border: 1px solid #26395c;\">" +
                "  <div style=\"text-align: center; margin-bottom: 24px;\">" +
                "    <div style=\"display: inline-block; width: 48px; height: 48px; line-height: 48px; border-radius: 12px; background-color: #315cf5; font-size: 24px;\">🗼</div>" +
                "    <h1 style=\"font-size: 22px; margin-top: 12px; font-weight: 800; color: #ffffff;\">Farol</h1>" +
                "    <p style=\"font-size: 13px; color: #94a3b8; margin: 0;\">Atualização de Cadastro</p>" +
                "  </div>" +
                "  <div style=\"background-color: #12203e; border-radius: 12px; padding: 24px; border: 1px solid #1e355b;\">" +
                "    <h2 style=\"font-size: 18px; margin-top: 0; color: #ffffff;\">Atualização sobre seu cadastro de mentor</h2>" +
                "    <p style=\"font-size: 14px; color: #cbd5e1; line-height: 1.6;\">" +
                "      Olá, <strong style=\"color: #ffffff;\">%s</strong>. Agradecemos muito o seu tempo e o interesse em atuar como mentor voluntário no Farol." +
                "    </p>" +
                "    <p style=\"font-size: 14px; color: #cbd5e1; line-height: 1.6;\">" +
                "      Após cuidadosa revisão das informações pela nossa equipe, comunicamos que seu perfil de mentor não foi aprovado para este ciclo." +
                "    </p>" +
                "    %s" +
                "    <p style=\"font-size: 13px; color: #94a3b8; line-height: 1.6; margin-top: 20px;\">" +
                "      Sua conta geral no Farol permanece ativa e você poderá utilizá-la normalmente para acompanhar seus próprios objetivos e ilhas." +
                "    </p>" +
                "  </div>" +
                "  <p style=\"font-size: 12px; color: #64748b; text-align: center; margin-top: 24px;\">" +
                "    Agradecemos sua compreensão e dedicação à comunidade." +
                "  </p>" +
                "</div>",
                nome != null ? nome : "candidato",
                blocoMotivoHtml
        );

        enviar(destinatario, assunto, texto.toString(), html);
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
