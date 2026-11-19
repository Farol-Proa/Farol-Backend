package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.CadastroUsuarioDTO;
import com.farol.farol_backend.dto.UsuarioRespostaDTO;
import com.farol.farol_backend.model.StatusUsuario;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Usuario criarUsuario(CadastroUsuarioDTO dados) {
        Usuario usuario = new Usuario();
        usuario.setNome(dados.getNome().trim());
        usuario.setEmail(normalizarEmail(dados.getEmail()));
        usuario.setSenhaHash(criptografarSenha(dados.getSenha()));
        usuario.setTelefone(dados.getTelefone());
        usuario.setDataNascimento(dados.getDataNascimento());
        usuario.setStatus(StatusUsuario.ATIVO);
        usuario.setEmailVerificado(false);
        usuario.setCriadoEm(LocalDateTime.now());
        usuario.setAtualizadoEm(LocalDateTime.now());
        return usuario;
    }

    public Usuario salvarUsuario(Usuario usuario) {
        return usuarioRepository.save(usuario);
    }

    public boolean emailExiste(String email) {
        return usuarioRepository.existsByEmailIgnoreCase(normalizarEmail(email));
    }

    public String criptografarSenha(String senha) {
        return passwordEncoder.encode(senha);
    }

    public boolean validarSenha(String senhaDigitada, String senhaHash) {
        return passwordEncoder.matches(senhaDigitada, senhaHash);
    }

    public Usuario autenticarUsuario(String email, String senha) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(normalizarEmail(email))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos."));

        if (!validarSenha(senha, usuario.getSenhaHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "E-mail ou senha inválidos.");
        }
        if (!usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Confirme seu e-mail antes de entrar.");
        }
        return usuario;
    }

    public Usuario cadastrarUsuario(CadastroUsuarioDTO dados) {
        String email = normalizarEmail(dados.getEmail());
        if (emailExiste(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este e-mail já está cadastrado.");
        }
        return salvarUsuario(criarUsuario(dados));
    }

    public UsuarioRespostaDTO converterParaResposta(Usuario usuario) {
        return new UsuarioRespostaDTO(usuario.getId(), usuario.getNome(), usuario.getEmail(),
                usuario.getTelefone(), usuario.getDataNascimento(), usuario.getStatus().name());
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
