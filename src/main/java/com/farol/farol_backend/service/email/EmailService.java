package com.farol.farol_backend.service.email;

import com.farol.farol_backend.model.PerfilMentor;

public interface EmailService {
    void enviarCodigoVerificacao(String destinatario, String nome, String codigo, int validadeMinutos);
    void enviarLinkRecuperacaoSenha(String destinatario, String nome, String link, int validadeHoras);
    void enviarNotificacaoNovoMentorAdmin(String destinatarioAdmin, PerfilMentor perfil, String linkAprovar, String linkRejeitar);
    void enviarNotificacaoMentorAprovado(String destinatario, String nome);
    void enviarNotificacaoMentorRejeitado(String destinatario, String nome, String motivoRejeicao);
}
