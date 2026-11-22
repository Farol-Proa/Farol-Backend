package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.TopicoRequestDTO;
import com.farol.farol_backend.dto.TopicoResponseDTO;
import com.farol.farol_backend.service.TopicoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/etapas/{etapaId}/topicos")
public class TopicoController {
    private final TopicoService service;
    public TopicoController(TopicoService service){this.service=service;}
    @GetMapping public List<TopicoResponseDTO> listar(@PathVariable Long etapaId,Authentication a){return service.listar(etapaId,a.getName());}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public TopicoResponseDTO criar(@PathVariable Long etapaId,@Valid @RequestBody TopicoRequestDTO dto,Authentication a){return service.criar(etapaId,dto,a.getName());}
    @PutMapping("/{id}") public TopicoResponseDTO atualizar(@PathVariable Long etapaId,@PathVariable Long id,@Valid @RequestBody TopicoRequestDTO dto,Authentication a){return service.atualizar(etapaId,id,dto,a.getName());}
    @PatchMapping("/{id}/progresso") public TopicoResponseDTO conclusao(@PathVariable Long etapaId,@PathVariable Long id,@RequestBody Conclusao body,Authentication a){return service.conclusao(etapaId,id,body.concluido(),a.getName());}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void excluir(@PathVariable Long etapaId,@PathVariable Long id,Authentication a){service.excluir(etapaId,id,a.getName());}
    public record Conclusao(boolean concluido){}
}
