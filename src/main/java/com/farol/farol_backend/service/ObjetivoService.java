package com.farol.farol_backend.service;

import org.springframework.transaction.annotation.Transactional;

import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.dto.ObjetivoCadastroDTO;
import com.farol.farol_backend.model.PrioridadeObjetivo;
import com.farol.farol_backend.model.OrigemCriacao;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.dto.ObjetivoRespostaDTO;
import com.farol.farol_backend.dto.ObjetivoArvoreRespostaDTO;
import com.farol.farol_backend.dto.EtapaArvoreRespostaDTO;
import com.farol.farol_backend.dto.TarefaArvoreRespostaDTO;
import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Tarefa;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.TarefaRepository;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Optional;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class ObjetivoService {

    private final ObjetivoRepository objetivoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EtapaRepository etapaRepository;
    private final TarefaRepository tarefaRepository;

    public ObjetivoService(
            ObjetivoRepository objetivoRepository,
            UsuarioRepository usuarioRepository,
            EtapaRepository etapaRepository,
            TarefaRepository tarefaRepository
    ) {
        this.objetivoRepository = objetivoRepository;
        this.usuarioRepository = usuarioRepository;
        this.etapaRepository = etapaRepository;
        this.tarefaRepository = tarefaRepository;
    }

    public List<ObjetivoRespostaDTO> listarObjetivos(String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        return objetivoRepository.findByUsuarioOrderByOrdemAsc(usuario)
                .stream()
                .map(ObjetivoRespostaDTO::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ObjetivoArvoreRespostaDTO> listarArvore(String email) {
        List<Objetivo> objetivos = objetivoRepository.findByUsuarioEmailOrderByOrdemAsc(email);
        if (objetivos.isEmpty()) return List.of();

        List<Long> objetivoIds = objetivos.stream().map(Objetivo::getId).toList();
        List<Etapa> etapas = etapaRepository.findByObjetivo_IdInOrderByObjetivo_IdAscOrdemAsc(objetivoIds);
        List<Long> etapaIds = etapas.stream().map(Etapa::getId).toList();
        List<Tarefa> tarefas = etapaIds.isEmpty() ? List.of()
                : tarefaRepository.findByEtapa_IdInOrderByEtapa_IdAscOrdemAsc(etapaIds);

        Map<Long, List<TarefaArvoreRespostaDTO>> tarefasPorEtapa = tarefas.stream()
                .map(TarefaArvoreRespostaDTO::new)
                .collect(Collectors.groupingBy(TarefaArvoreRespostaDTO::getEtapaId));
        Map<Long, List<EtapaArvoreRespostaDTO>> etapasPorObjetivo = new java.util.HashMap<>();
        for (Etapa etapa : etapas) {
            List<TarefaArvoreRespostaDTO> tarefasDaEtapa = tarefasPorEtapa.getOrDefault(etapa.getId(), List.of());
            etapasPorObjetivo.computeIfAbsent(etapa.getObjetivo().getId(), ignored -> new ArrayList<>())
                    .add(new EtapaArvoreRespostaDTO(etapa, tarefasDaEtapa));
        }

        return objetivos.stream()
                .map(objetivo -> new ObjetivoArvoreRespostaDTO(
                        objetivo, etapasPorObjetivo.getOrDefault(objetivo.getId(), List.of())))
                .toList();
    }
    public ObjetivoRespostaDTO cadastrarObjetivo(ObjetivoCadastroDTO dto, String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        Objetivo objetivo = new Objetivo();

        objetivo.setTitulo(dto.getTitulo());
        objetivo.setDescricao(dto.getDescricao());
        objetivo.setPrazo(dto.getPrazo());

        if (dto.getPrioridade() != null && !dto.getPrioridade().isBlank()) {
            objetivo.setPrioridade(
                    PrioridadeObjetivo.valueOf(dto.getPrioridade().toUpperCase())
            );
        }

        objetivo.setUsuario(usuario);
        objetivo.setStatus(StatusObjetivo.NAO_INICIADO);
        objetivo.setOrigemCriacao(OrigemCriacao.MANUAL);

        objetivo.setOrdem(
                objetivoRepository.findByUsuarioOrderByOrdemAsc(usuario).size()
        );

        Objetivo objetivoSalvo = objetivoRepository.save(objetivo);

        return new ObjetivoRespostaDTO(objetivoSalvo);
    }

    public void excluirObjetivo(Long objetivoId, String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        Objetivo objetivo = objetivoRepository.findById(objetivoId)
                .orElseThrow(() -> new RuntimeException("Objetivo não encontrado"));

        if (!objetivo.getUsuario().getId().equals(usuario.getId())) {
            throw new RuntimeException("Você não tem permissão para excluir este objetivo.");
        }

        objetivoRepository.delete(objetivo);
    }

}