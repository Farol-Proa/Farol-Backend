package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.CadastroUsuarioDTO;
import com.farol.farol_backend.dto.EmailRequestDTO;
import com.farol.farol_backend.dto.LoginRespostaDTO;
import com.farol.farol_backend.dto.LoginUsuarioDTO;
import com.farol.farol_backend.dto.ResetPasswordDTO;
import com.farol.farol_backend.dto.TokenRequestDTO;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.security.JwtService;
import com.farol.farol_backend.service.ContaTokenService;
import com.farol.farol_backend.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private static final Logger LOGGER = LoggerFactory.getLogger(UsuarioController.class);
    private final UsuarioService usuarioService;
    private final JwtService jwtService;
    private final ContaTokenService contaTokenService;

    public UsuarioController(UsuarioService usuarioService, JwtService jwtService,
                             ContaTokenService contaTokenService) {
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
        this.contaTokenService = contaTokenService;
    }

    @PostMapping("/cadastro")
    public ResponseEntity<Map<String, String>> cadastrar(
            @Valid @RequestBody CadastroUsuarioDTO dados) {
        Usuario usuario = usuarioService.cadastrarUsuario(dados);
        String mensagem = "Cadastro recebido. Enviamos uma confirmação para seu e-mail.";
        try {
            contaTokenService.enviarVerificacaoInicial(usuario);
        } catch (MailException erro) {
            LOGGER.warn("Não foi possível enviar o e-mail inicial de confirmação.");
            mensagem = "Conta criada, mas não foi possível enviar o e-mail agora. Solicite um novo link.";
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "mensagem", mensagem));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginRespostaDTO> login(@Valid @RequestBody LoginUsuarioDTO dados) {
        Usuario usuario = usuarioService.autenticarUsuario(dados.getEmail(), dados.getSenha());
        return ResponseEntity.ok(new LoginRespostaDTO(
                usuarioService.converterParaResposta(usuario), jwtService.gerarToken(usuario)));
    }

    @PostMapping("/verificar-email")
    public ResponseEntity<Map<String, String>> verificarEmail(@Valid @RequestBody TokenRequestDTO dados) {
        contaTokenService.verificarEmail(dados.getToken());
        return ResponseEntity.ok(Map.of("mensagem", "E-mail confirmado com sucesso."));
    }

    @PostMapping("/reenviar-verificacao")
    public ResponseEntity<Map<String, String>> reenviarVerificacao(@Valid @RequestBody EmailRequestDTO dados) {
        try {
            contaTokenService.reenviarVerificacao(dados.getEmail());
        } catch (MailException erro) {
            LOGGER.warn("Não foi possível enviar um e-mail de confirmação.");
        }
        return ResponseEntity.ok(Map.of("mensagem",
                "Se a conta precisar de confirmação, enviaremos um novo link."));
    }

    @PostMapping("/solicitar-recuperacao")
    public ResponseEntity<Map<String, String>> solicitarRecuperacao(@Valid @RequestBody EmailRequestDTO dados) {
        try {
            contaTokenService.solicitarRecuperacao(dados.getEmail());
        } catch (MailException erro) {
            LOGGER.warn("Não foi possível enviar um e-mail de recuperação.");
        }
        return ResponseEntity.ok(Map.of("mensagem",
                "Se existir uma conta associada ao endereço, enviaremos instruções."));
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<Map<String, String>> redefinirSenha(@Valid @RequestBody ResetPasswordDTO dados) {
        contaTokenService.redefinirSenha(dados.getToken(), dados.getSenha());
        return ResponseEntity.ok(Map.of("mensagem", "Senha redefinida com sucesso."));
    }
}
