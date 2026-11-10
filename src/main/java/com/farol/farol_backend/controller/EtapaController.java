
package com.farol.farol_backend.controller;

import com.farol.farol_backend.service.EtapaService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.farol.farol_backend.dto.EtapaCadastroDTO;
import com.farol.farol_backend.dto.EtapaRespostaDTO;

import java.util.List;

@RestController
@RequestMapping("/api")
public class EtapaController {

    private final EtapaService etapaService;

    public EtapaController(EtapaService etapaService) {
        this.etapaService = etapaService;
    }


    @GetMapping("/objetivos/{objetivoId}/etapas")
    public ResponseEntity<List<EtapaRespostaDTO>> listarEtapas(
            @PathVariable Long objetivoId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                etapaService.listarEtapas(
                        objetivoId,
                        authentication.getName()
                )
        );
    }

    @PostMapping("/objetivos/{objetivoId}/etapas")
    public ResponseEntity<EtapaRespostaDTO> cadastrarEtapa(
            @PathVariable Long objetivoId,
            @RequestBody EtapaCadastroDTO dto,
            Authentication authentication
    ) {
        return ResponseEntity.status(201)
                .body(etapaService.cadastrarEtapa(
                        objetivoId,
                        dto,
                        authentication.getName()
                ));
    }

    @PutMapping("/etapas/{etapaId}")
    public ResponseEntity<EtapaRespostaDTO> atualizarEtapa(
            @PathVariable Long etapaId,
            @RequestBody EtapaCadastroDTO dto,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                etapaService.atualizarEtapa(
                        etapaId,
                        dto,
                        authentication.getName()
                )
        );
    }

    @DeleteMapping("/etapas/{etapaId}")
    public ResponseEntity<Void> excluirEtapa(
            @PathVariable Long etapaId,
            Authentication authentication
    ) {
        etapaService.excluirEtapa(
                etapaId,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }

}
