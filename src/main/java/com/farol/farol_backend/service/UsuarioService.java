package com.farol.farol_backend.service;

import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.farol.farol_backend.dto.CadastroUsuarioDTO;
import com.farol.farol_backend.model.StatusUsuario;
import java.time.LocalDateTime;
import com.farol.farol_backend.dto.UsuarioRespostaDTO;

import java.util.Optional;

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

        usuario.setNome(dados.getNome());
        usuario.setEmail(dados.getEmail());
        usuario.setSenhaHash(criptografarSenha(dados.getSenha()));
        usuario.setTelefone(dados.getTelefone());
        usuario.setDataNascimento(dados.getDataNascimento());

        usuario.setStatus(StatusUsuario.ATIVO);

        usuario.setCriadoEm(LocalDateTime.now());
        usuario.setAtualizadoEm(LocalDateTime.now());

        return usuario;
    }

    public Usuario salvarUsuario(Usuario usuario) {
        return usuarioRepository.save(usuario);
    }

    public boolean emailExiste(String email) {
        return usuarioRepository.findByEmail(email).isPresent();
    }

    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email);
    }

    public String criptografarSenha(String senha) {
        return passwordEncoder.encode(senha);
    }

    public boolean validarSenha(String senhaDigitada, String senhaHash) {
        return passwordEncoder.matches(senhaDigitada, senhaHash);
    }

    public Usuario autenticarUsuario(String email, String senha) {

        Usuario usuario = buscarPorEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("E-mail ou senha inválidos."));

        if (!validarSenha(senha, usuario.getSenhaHash())) {
            throw new IllegalArgumentException("E-mail ou senha inválidos.");
        }

        return usuario;
    }

    public boolean cadastrarEmailDisponivel(String email) {
        return !usuarioRepository.findByEmail(email).isPresent();
    }

    public Usuario cadastrarUsuario(CadastroUsuarioDTO dados) {

        if (!cadastrarEmailDisponivel(dados.getEmail())) {
            throw new IllegalArgumentException("Este e-mail já está cadastrado.");
        }

        Usuario usuario = criarUsuario(dados);

        return salvarUsuario(usuario);
    }

    public UsuarioRespostaDTO converterParaResposta(Usuario usuario) {

        return new UsuarioRespostaDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getDataNascimento(),
                usuario.getStatus().name()
        );

    }

}