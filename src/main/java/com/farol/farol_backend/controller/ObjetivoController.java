package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.ObjetivoCadastroDTO;
import com.farol.farol_backend.dto.ObjetivoRespostaDTO;
import com.farol.farol_backend.dto.ObjetivoArvoreRespostaDTO;
import com.farol.farol_backend.service.ObjetivoService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/objetivos")
public class ObjetivoController {

    private final ObjetivoService objetivoService;

    public ObjetivoController(ObjetivoService objetivoService) {
        this.objetivoService = objetivoService;
    }

    @GetMapping("/arvore")
    public List<ObjetivoArvoreRespostaDTO> listarArvore(Authentication authentication) {
        return objetivoService.listarArvore(authentication.getName());
    }
    @GetMapping
    public List<ObjetivoRespostaDTO> listar(Authentication authentication) {
        return objetivoService.listarObjetivos(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObjetivoRespostaDTO cadastrar(
            @RequestBody ObjetivoCadastroDTO dto,
            Authentication authentication
    ) {
        return objetivoService.cadastrarObjetivo(dto, authentication.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(
            @PathVariable Long id,
            Authentication authentication
    ) {
        objetivoService.excluirObjetivo(id, authentication.getName());
    }
}