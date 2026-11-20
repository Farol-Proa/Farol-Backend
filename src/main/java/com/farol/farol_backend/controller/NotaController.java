package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.NotaCadastroDTO;
import com.farol.farol_backend.dto.NotaRespostaDTO;
import com.farol.farol_backend.service.NotaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notas")
public class NotaController {
    private final NotaService notaService;

    public NotaController(NotaService notaService) {
        this.notaService = notaService;
    }

    @GetMapping
    public List<NotaRespostaDTO> listar(Authentication authentication) {
        return notaService.listar(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotaRespostaDTO criar(@RequestBody NotaCadastroDTO dto, Authentication authentication) {
        return notaService.criar(dto, authentication.getName());
    }

    @PutMapping("/{id}")
    public NotaRespostaDTO atualizar(
            @PathVariable Long id,
            @RequestBody NotaCadastroDTO dto,
            Authentication authentication
    ) {
        return notaService.atualizar(id, dto, authentication.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id, Authentication authentication) {
        notaService.excluir(id, authentication.getName());
    }
}