
package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.TarefaCadastroDTO;
import com.farol.farol_backend.dto.TarefaRespostaDTO;
import com.farol.farol_backend.service.TarefaService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api")
public class TarefaController {

    private final TarefaService tarefaService;

    public TarefaController(TarefaService tarefaService) {
        this.tarefaService = tarefaService;
    }

    @GetMapping("/etapas/{etapaId}/tarefas")
    public ResponseEntity<List<TarefaRespostaDTO>> listarTarefas(
            @PathVariable Long etapaId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                tarefaService.listarTarefas(
                        etapaId,
                        authentication.getName()
                )
        );
    }

    @PostMapping("/etapas/{etapaId}/tarefas")
    public ResponseEntity<TarefaRespostaDTO> cadastrarTarefa(
            @PathVariable Long etapaId,
            @RequestBody TarefaCadastroDTO dto,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tarefaService.cadastrarTarefa(
                        etapaId,
                        dto,
                        authentication.getName()
                ));
    }

    @PatchMapping("/tarefas/{id}/conclusao")
    public ResponseEntity<TarefaRespostaDTO> atualizarConclusao(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> dados,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                tarefaService.atualizarConclusao(
                        id,
                        dados.get("concluida"),
                        authentication.getName()
                )
        );
    }

    @PutMapping("/tarefas/{id}")
    public ResponseEntity<TarefaRespostaDTO> atualizar(@PathVariable Long id, @RequestBody TarefaCadastroDTO dto, Authentication authentication) {
        return ResponseEntity.ok(tarefaService.atualizar(id, dto, authentication.getName()));
    }

    @PatchMapping("/tarefas/{id}/prazo")
    public ResponseEntity<TarefaRespostaDTO> atualizarPrazo(@PathVariable Long id, @RequestBody Map<String, LocalDateTime> dados, Authentication authentication) {
        return ResponseEntity.ok(tarefaService.atualizarPrazo(id, dados.get("prazo"), authentication.getName()));
    }

    @DeleteMapping("/tarefas/{id}")
    public ResponseEntity<Void> excluirTarefa(
            @PathVariable Long id,
            Authentication authentication
    ) {
        tarefaService.excluirTarefa(
                id,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }
}
