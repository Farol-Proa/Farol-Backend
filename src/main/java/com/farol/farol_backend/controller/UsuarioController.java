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

@RestController
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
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
    public ResponseEntity<UsuarioRespostaDTO> login(
            @Valid @RequestBody LoginUsuarioDTO dados) {

        var usuario = usuarioService.autenticarUsuario(
                dados.getEmail(),
                dados.getSenha()
        );

        UsuarioRespostaDTO resposta =
                usuarioService.converterParaResposta(usuario);

        return ResponseEntity.ok(resposta);
    }

}
