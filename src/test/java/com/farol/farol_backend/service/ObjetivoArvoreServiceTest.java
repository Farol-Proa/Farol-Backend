package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.ObjetivoArvoreRespostaDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ObjetivoArvoreServiceTest {
    private ObjetivoRepository objetivoRepository;
    private EtapaRepository etapaRepository;
    private TarefaRepository tarefaRepository;
    private UsuarioRepository usuarioRepository;
    private ObjetivoService objetivoService;

    @BeforeEach
    void configurar() {
        objetivoRepository = mock(ObjetivoRepository.class);
        etapaRepository = mock(EtapaRepository.class);
        tarefaRepository = mock(TarefaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        objetivoService = new ObjetivoService(objetivoRepository, usuarioRepository, etapaRepository, tarefaRepository);
    }

    @Test
    void retornaHierarquiaDoUsuarioComStatusEDataDeTarefaSemDuplicar() {
        String email = "ana@farol.test";
        Usuario usuario = new Usuario();
        Objetivo objetivo = new Objetivo();
        ReflectionTestUtils.setField(objetivo, "id", 10L);
        objetivo.setUsuario(usuario);
        objetivo.setTitulo("Aprender Java");
        Etapa etapa = new Etapa();
        ReflectionTestUtils.setField(etapa, "id", 20L);
        etapa.setObjetivo(objetivo);
        etapa.setTitulo("Fundamentos");
        etapa.setStatus(StatusEtapa.EM_ANDAMENTO);
        Tarefa tarefa = new Tarefa();
        ReflectionTestUtils.setField(tarefa, "id", 30L);
        tarefa.setEtapa(etapa);
        tarefa.setTitulo("Estudar classes");
        tarefa.setPrazo(LocalDate.of(2026, 11, 20));
        tarefa.setConcluida(false);
        when(objetivoRepository.findByUsuarioEmailOrderByOrdemAsc(email)).thenReturn(List.of(objetivo));
        when(etapaRepository.findByObjetivo_IdInOrderByObjetivo_IdAscOrdemAsc(List.of(objetivo.getId())))
                .thenReturn(List.of(etapa));
        when(tarefaRepository.findByEtapa_IdInOrderByEtapa_IdAscOrdemAsc(List.of(etapa.getId())))
                .thenReturn(List.of(tarefa));

        List<ObjetivoArvoreRespostaDTO> arvore = objetivoService.listarArvore(email);

        assertEquals(1, arvore.size());
        assertEquals(1, arvore.getFirst().getEtapas().size());
        assertEquals(1, arvore.getFirst().getEtapas().getFirst().getTarefas().size());
        var respostaTarefa = arvore.getFirst().getEtapas().getFirst().getTarefas().getFirst();
        assertEquals(LocalDate.of(2026, 11, 20), respostaTarefa.getPrazo());
        assertEquals("NAO_INICIADA", respostaTarefa.getStatus());
        assertEquals(StatusEtapa.EM_ANDAMENTO, arvore.getFirst().getEtapas().getFirst().getStatus());
        verify(etapaRepository, times(1)).findByObjetivo_IdInOrderByObjetivo_IdAscOrdemAsc(anyList());
        verify(tarefaRepository, times(1)).findByEtapa_IdInOrderByEtapa_IdAscOrdemAsc(anyList());
    }

    @Test
    void conservaObjetivoSemEtapas() {
        String email = "ana@farol.test";
        Usuario usuario = new Usuario();
        Objetivo objetivo = new Objetivo();
        ReflectionTestUtils.setField(objetivo, "id", 10L);
        objetivo.setTitulo("Novo");
        when(objetivoRepository.findByUsuarioEmailOrderByOrdemAsc(email)).thenReturn(List.of(objetivo));

        var arvore = objetivoService.listarArvore("ana@farol.test");

        assertTrue(arvore.getFirst().getEtapas().isEmpty());
    }
}
