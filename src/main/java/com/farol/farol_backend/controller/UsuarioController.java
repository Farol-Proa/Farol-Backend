package com.farol.farol_backend.controller;

import com.farol.farol_backend.service.UsuarioService;
import org.springframework.web.bind.annotation.RestController;
import com.farol.farol_backend.dto.CadastroUsuarioDTO;
import com.farol.farol_backend.dto.UsuarioRespostaDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.farol.farol_backend.dto.LoginUsuarioDTO;
import com.farol.farol_backend.dto.LoginRespostaDTO;
import com.farol.farol_backend.security.JwtService;

@RestController
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final JwtService jwtService;

    public UsuarioController(UsuarioService usuarioService, JwtService jwtService) {
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
    }

    @PostMapping("/api/usuarios/cadastro")
    public ResponseEntity<UsuarioRespostaDTO> cadastrar(
            @Valid @RequestBody CadastroUsuarioDTO dados) {

        var usuario = usuarioService.cadastrarUsuario(dados);

        UsuarioRespostaDTO resposta =
                usuarioService.converterParaResposta(usuario);

        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @PostMapping("/api/usuarios/login")
    public ResponseEntity<LoginRespostaDTO> login(
            @Valid @RequestBody LoginUsuarioDTO dados) {

        var usuario = usuarioService.autenticarUsuario(
                dados.getEmail(),
                dados.getSenha()
        );

        UsuarioRespostaDTO usuarioResposta =
                usuarioService.converterParaResposta(usuario);

        String token = jwtService.gerarToken(usuario.getEmail());

        LoginRespostaDTO resposta =
                new LoginRespostaDTO(usuarioResposta, token);

        return ResponseEntity.ok(resposta);
    }
}