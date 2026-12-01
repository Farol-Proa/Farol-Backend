package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ConexaoDestinoFinalDTO;
import com.farol.farol_backend.dto.PosicaoIlhaDTO;
import com.farol.farol_backend.dto.ObjetivoCadastroDTO;
import com.farol.farol_backend.dto.ObjetivoRespostaDTO;
import com.farol.farol_backend.service.ObjetivoService;
import com.farol.farol_backend.service.MapaArvoreService;
import com.farol.farol_backend.service.ai.GenerationService;
import com.farol.farol_backend.dto.MapaArvoreDTO;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/objetivos")
public class ObjetivoController {

    private final ObjetivoService objetivoService;
    private final MapaArvoreService mapaArvoreService;
    private final GenerationService generationService;

    public ObjetivoController(
            ObjetivoService objetivoService,
            MapaArvoreService mapaArvoreService,
            GenerationService generationService
    ) {
        this.objetivoService = objetivoService;
        this.mapaArvoreService = mapaArvoreService;
        this.generationService = generationService;
    }

    @PostMapping("/gerar")
    @ResponseStatus(HttpStatus.CREATED)
    public MapaArvoreDTO gerarComIa(
            @Valid @RequestBody GerarMapaIaRequestDTO dto,
            Authentication authentication
    ) {
        return generationService.gerarMapa(dto, authentication.getName());
    }

    @GetMapping("/arvore")
    public List<MapaArvoreDTO> arvore(Authentication authentication) {
        return mapaArvoreService.listar(authentication.getName());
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

    @GetMapping("/{id}")
    public MapaArvoreDTO buscar(@PathVariable Long id, Authentication authentication) {
        return mapaArvoreService.buscar(id, authentication.getName());
    }

    @PatchMapping("/{id}/destino-final/posicao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void posicionarDestinoFinal(@PathVariable Long id, @Valid @RequestBody PosicaoIlhaDTO dto,
                                      Authentication authentication) {
        mapaArvoreService.posicionarDestinoFinal(id, dto, authentication.getName());
    }

    @PatchMapping("/{id}/destino-final/conexao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void conectarDestinoFinal(@PathVariable Long id, @Valid @RequestBody ConexaoDestinoFinalDTO dto,
                                     Authentication authentication) {
        mapaArvoreService.conectarDestinoFinal(id, dto.etapaId(), authentication.getName());
    }

    @PutMapping("/{id}")
    public ObjetivoRespostaDTO atualizar(@PathVariable Long id, @RequestBody ObjetivoCadastroDTO dto, Authentication authentication) {
        return objetivoService.atualizar(id, dto, authentication.getName());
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
