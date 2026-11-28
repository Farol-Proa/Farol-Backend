package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.IntensivoDTO;
import com.farol.farol_backend.service.IntensivoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/intensivo")
public class IntensivoController {

    private final IntensivoService intensivoService;

    public IntensivoController(IntensivoService intensivoService) {
        this.intensivoService = intensivoService;
    }

    @GetMapping
    public ResponseEntity<IntensivoDTO> obterIntensivo(Authentication authentication) {
        IntensivoDTO intensivo = intensivoService.calcularIntensivo(authentication.getName());
        return ResponseEntity.ok(intensivo);
    }
}
