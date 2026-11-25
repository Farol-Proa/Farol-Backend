package com.farol.farol_backend.event;

public class UsuarioEmailVerificadoEvent {

    private final Long usuarioId;

    public UsuarioEmailVerificadoEvent(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }
}
