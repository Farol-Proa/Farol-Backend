
package com.farol.farol_backend.controller;

import com.farol.farol_backend.service.EtapaService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.farol.farol_backend.dto.EtapaCadastroDTO;
import com.farol.farol_backend.dto.EtapaRespostaDTO;

import java.util.List;
import com.farol.farol_backend.dto.PosicaoIlhaDTO;
import com.farol.farol_backend.dto.ConteudoIlhaDTO;
import jakarta.validation.Valid;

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

    @GetMapping("/etapas/{etapaId}")
    public EtapaRespostaDTO buscarEtapa(@PathVariable Long etapaId, Authentication authentication) {
        return etapaService.buscarEtapa(etapaId, authentication.getName());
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

    @PatchMapping("/etapas/{etapaId}/posicao")
    public EtapaRespostaDTO atualizarPosicao(@PathVariable Long etapaId, @Valid @RequestBody PosicaoIlhaDTO dto, Authentication auth) {
        return etapaService.atualizarPosicao(etapaId, dto, auth.getName());
    }

    @GetMapping("/etapas/{etapaId}/conteudo")
    public ConteudoIlhaDTO conteudo(@PathVariable Long etapaId, Authentication auth) { return etapaService.conteudo(etapaId, auth.getName()); }

    @PutMapping("/etapas/{etapaId}/conteudo")
    public ConteudoIlhaDTO salvarConteudo(@PathVariable Long etapaId, @RequestBody ConteudoIlhaDTO dto, Authentication auth) { return etapaService.salvarConteudo(etapaId, dto, auth.getName()); }

}
