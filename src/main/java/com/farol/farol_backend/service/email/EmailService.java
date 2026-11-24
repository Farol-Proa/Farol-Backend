package com.farol.farol_backend.service.email;

public interface EmailService {
    void enviarCodigoVerificacao(String destinatario, String nome, String codigo, int validadeMinutos);
    void enviarLinkRecuperacaoSenha(String destinatario, String nome, String link, int validadeHoras);
}
