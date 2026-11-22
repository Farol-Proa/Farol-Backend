package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.NotaAtualizacaoDTO;
import com.farol.farol_backend.dto.NotaRequestDTO;
import com.farol.farol_backend.dto.NotaResponseDTO;
import com.farol.farol_backend.service.NotaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notas")
public class NotaController {
    private final NotaService service;
    public NotaController(NotaService service) { this.service = service; }

    @GetMapping
    public List<NotaResponseDTO> listar(@RequestParam(required = false) Long objetivoId,
                                        @RequestParam(required = false) Long etapaId,
                                        Authentication auth) {
        return service.listar(auth.getName(), objetivoId, etapaId);
    }

    @GetMapping("/{id}")
    public NotaResponseDTO buscar(@PathVariable Long id, Authentication auth) {
        return service.buscar(id, auth.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotaResponseDTO criar(@Valid @RequestBody NotaRequestDTO dto, Authentication auth) {
        return service.criar(dto, auth.getName());
    }

    @PutMapping("/{id}")
    public NotaResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody NotaAtualizacaoDTO dto,
                                     Authentication auth) {
        return service.atualizar(id, dto, auth.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id, Authentication auth) {
        service.excluir(id, auth.getName());
    }
}
