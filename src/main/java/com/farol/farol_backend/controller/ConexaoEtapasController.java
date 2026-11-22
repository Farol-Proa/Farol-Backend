package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.ConexaoRequestDTO;
import com.farol.farol_backend.dto.ConexaoResponseDTO;
import com.farol.farol_backend.service.ConexaoEtapasService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ConexaoEtapasController {
    private final ConexaoEtapasService service;
    public ConexaoEtapasController(ConexaoEtapasService service) { this.service = service; }

    @GetMapping("/objetivos/{objetivoId}/conexoes")
    public List<ConexaoResponseDTO> listar(@PathVariable Long objetivoId, Authentication auth) { return service.listar(objetivoId, auth.getName()); }

    @PostMapping("/objetivos/{objetivoId}/conexoes")
    @ResponseStatus(HttpStatus.CREATED)
    public ConexaoResponseDTO criar(@PathVariable Long objetivoId, @Valid @RequestBody ConexaoRequestDTO dto, Authentication auth) { return service.criar(objetivoId, dto, auth.getName()); }

    @DeleteMapping("/conexoes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id, Authentication auth) { service.excluir(id, auth.getName()); }
}
