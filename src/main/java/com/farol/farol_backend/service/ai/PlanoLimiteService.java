package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

@Service
public class PlanoLimiteService {

    public static final int LIMITE_FREEMIUM = 4;
    public static final int LIMITE_PREMIUM = 8;

    private final UsuarioRepository usuarioRepository;

    public PlanoLimiteService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public boolean isPremium(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) {
            return false;
        }
        try {
            return usuarioRepository.countAssinaturasPremiumAtivas(usuario.getId()) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    public int obterLimiteMapasAtivos(Usuario usuario) {
        return isPremium(usuario) ? LIMITE_PREMIUM : LIMITE_FREEMIUM;
    }
}
