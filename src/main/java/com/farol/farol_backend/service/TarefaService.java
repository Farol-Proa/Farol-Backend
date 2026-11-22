
package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.TarefaCadastroDTO;
import com.farol.farol_backend.dto.TarefaRespostaDTO;
import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Tarefa;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.TarefaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TarefaService {

    private final TarefaRepository tarefaRepository;
    private final EtapaRepository etapaRepository;

    public TarefaService(
            TarefaRepository tarefaRepository,
            EtapaRepository etapaRepository
    ) {
        this.tarefaRepository = tarefaRepository;
        this.etapaRepository = etapaRepository;
    }

    @Transactional
    public TarefaRespostaDTO cadastrarTarefa(
            Long etapaId,
            TarefaCadastroDTO dto,
            String email
    ) {
        Etapa etapa = etapaRepository.findById(etapaId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Etapa não encontrada.")
                );

        if (!etapaRepository.existsByIdAndObjetivoUsuarioEmail(etapaId, email)) {
            throw new IllegalArgumentException("Etapa não encontrada.");
        }

        Tarefa tarefa = new Tarefa();

        tarefa.setEtapa(etapa);
        tarefa.setTitulo(dto.getTitulo());
        tarefa.setDescricao(dto.getDescricao());
        tarefa.setObrigatoria(dto.getObrigatoria() == null || dto.getObrigatoria());
        tarefa.setPrazo(dto.getPrazo());

        if (dto.getOrdem() != null) {
            tarefa.setOrdem(dto.getOrdem());
        } else {
            tarefa.setOrdem(
                    (int) tarefaRepository.countByEtapa_Id(etapaId)
            );
        }

        Tarefa salva = tarefaRepository.save(tarefa);

        return converterParaDTO(salva);
    }

    @Transactional(readOnly = true)
    public List<TarefaRespostaDTO> listarTarefas(Long etapaId, String email) {

        if (!etapaRepository.existsByIdAndObjetivoUsuarioEmail(etapaId, email)) {
            throw new IllegalArgumentException("Etapa não encontrada.");
        }

        return tarefaRepository
                .findByEtapa_IdOrderByOrdemAsc(etapaId)
                .stream()
                .map(this::converterParaDTO)
                .toList();
    }

    @Transactional
    public TarefaRespostaDTO atualizarConclusao(
            Long tarefaId,
            Boolean concluida,
            String email
    ) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Tarefa não encontrada.")
                );

        if (!etapaRepository.existsByIdAndObjetivoUsuarioEmail(
                tarefa.getEtapa().getId(), email)) {
            throw new IllegalArgumentException("Tarefa não encontrada.");
        }

        tarefa.setConcluida(concluida);

        Tarefa atualizada = tarefaRepository.save(tarefa);

        return converterParaDTO(atualizada);
    }

    @Transactional
    public TarefaRespostaDTO atualizar(Long id, TarefaCadastroDTO dto, String email) {
        Tarefa tarefa = tarefaRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Tarefa não encontrada."));
        if (!etapaRepository.existsByIdAndObjetivoUsuarioEmail(tarefa.getEtapa().getId(), email)) throw new IllegalArgumentException("Tarefa não encontrada.");
        if (dto.getTitulo() != null) tarefa.setTitulo(dto.getTitulo());
        tarefa.setDescricao(dto.getDescricao());
        if (dto.getObrigatoria() != null) tarefa.setObrigatoria(dto.getObrigatoria());
        tarefa.setPrazo(dto.getPrazo());
        if (dto.getOrdem() != null) tarefa.setOrdem(dto.getOrdem());
        return converterParaDTO(tarefaRepository.save(tarefa));
    }

    @Transactional
    public TarefaRespostaDTO atualizarPrazo(Long id, java.time.LocalDateTime prazo, String email) {
        Tarefa tarefa=tarefaRepository.findById(id).orElseThrow(()->new IllegalArgumentException("Tarefa não encontrada."));
        if(!etapaRepository.existsByIdAndObjetivoUsuarioEmail(tarefa.getEtapa().getId(),email)) throw new IllegalArgumentException("Tarefa não encontrada.");
        tarefa.setPrazo(prazo); return converterParaDTO(tarefaRepository.save(tarefa));
    }

    @Transactional
    public void excluirTarefa(Long tarefaId, String email) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Tarefa não encontrada.")
                );

        if (!etapaRepository.existsByIdAndObjetivoUsuarioEmail(
                tarefa.getEtapa().getId(), email)) {
            throw new IllegalArgumentException("Tarefa não encontrada.");
        }

        tarefaRepository.delete(tarefa);
    }

    private TarefaRespostaDTO converterParaDTO(Tarefa tarefa) {

        return new TarefaRespostaDTO(
                tarefa.getId(),
                tarefa.getEtapa().getId(),
                tarefa.getTitulo(),
                tarefa.getDescricao(),
                tarefa.getOrdem(),
                tarefa.getConcluida(),
                tarefa.getCriadoEm(),
                tarefa.getAtualizadoEm()
                , tarefa.getObrigatoria(), tarefa.getPrazo(), tarefa.getOrigemCriacao().name()
        );
    }
}
