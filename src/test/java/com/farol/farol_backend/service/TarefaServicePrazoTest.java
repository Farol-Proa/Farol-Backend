package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.TarefaCadastroDTO;
import com.farol.farol_backend.dto.TarefaRespostaDTO;
import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Tarefa;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.TarefaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TarefaServicePrazoTest {
    private TarefaRepository tarefaRepository;
    private EtapaRepository etapaRepository;
    private TarefaService tarefaService;

    @BeforeEach
    void configurar() {
        tarefaRepository = mock(TarefaRepository.class);
        etapaRepository = mock(EtapaRepository.class);
        tarefaService = new TarefaService(tarefaRepository, etapaRepository);
    }

    @Test
    void criaTarefaComPrazo() {
        Etapa etapa = new Etapa();
        LocalDate prazo = LocalDate.of(2026, 11, 20);
        TarefaCadastroDTO dto = new TarefaCadastroDTO();
        dto.setTitulo("Entregar atividade");
        dto.setPrazo(prazo);
        when(etapaRepository.findById(8L)).thenReturn(Optional.of(etapa));
        when(etapaRepository.existsByIdAndObjetivoUsuarioEmail(8L, "aluno@farol.com"))
                .thenReturn(true);
        when(tarefaRepository.countByEtapa_Id(null)).thenReturn(0L);
        when(tarefaRepository.save(any(Tarefa.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        TarefaRespostaDTO resposta = tarefaService.cadastrarTarefa(8L, dto, "aluno@farol.com");

        assertEquals(prazo, resposta.getPrazo());
    }

    @Test
    void criaTarefaSemPrazo() {
        Etapa etapa = new Etapa();
        TarefaCadastroDTO dto = new TarefaCadastroDTO();
        dto.setTitulo("Estudar conteúdo");
        when(etapaRepository.findById(9L)).thenReturn(Optional.of(etapa));
        when(etapaRepository.existsByIdAndObjetivoUsuarioEmail(9L, "aluno@farol.com"))
                .thenReturn(true);
        when(tarefaRepository.countByEtapa_Id(null)).thenReturn(0L);
        when(tarefaRepository.save(any(Tarefa.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        TarefaRespostaDTO resposta = tarefaService.cadastrarTarefa(9L, dto, "aluno@farol.com");

        assertNull(resposta.getPrazo());
    }

    @Test
    void atualizaPrazoSemAlterarConclusao() {
        Tarefa tarefa = tarefaExistente();
        tarefa.setConcluida(true);
        LocalDate prazo = LocalDate.of(2026, 11, 20);
        when(tarefaRepository.findById(7L)).thenReturn(Optional.of(tarefa));
        when(etapaRepository.existsByIdAndObjetivoUsuarioEmail(null, "aluno@farol.com"))
                .thenReturn(true);
        when(tarefaRepository.save(any(Tarefa.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        TarefaRespostaDTO resposta = tarefaService.atualizarPrazo(7L, prazo, "aluno@farol.com");

        assertEquals(prazo, resposta.getPrazo());
        assertTrue(resposta.getConcluida());
    }

    @Test
    void limpaPrazoDaTarefaComValorNulo() {
        Tarefa tarefa = tarefaExistente();
        tarefa.setPrazo(LocalDate.of(2026, 11, 20));
        when(tarefaRepository.findById(7L)).thenReturn(Optional.of(tarefa));
        when(etapaRepository.existsByIdAndObjetivoUsuarioEmail(null, "aluno@farol.com"))
                .thenReturn(true);
        when(tarefaRepository.save(any(Tarefa.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        TarefaRespostaDTO resposta = tarefaService.atualizarPrazo(7L, null, "aluno@farol.com");

        assertNull(resposta.getPrazo());
    }

    @Test
    void naoAtualizaPrazoDeTarefaDeOutroUsuario() {
        Tarefa tarefa = tarefaExistente();
        when(tarefaRepository.findById(7L)).thenReturn(Optional.of(tarefa));
        when(etapaRepository.existsByIdAndObjetivoUsuarioEmail(null, "aluno@farol.com"))
                .thenReturn(false);

        assertThrows(RuntimeException.class,
                () -> tarefaService.atualizarPrazo(7L, LocalDate.of(2026, 11, 20), "aluno@farol.com"));
        verify(tarefaRepository, never()).save(any(Tarefa.class));
    }

    private Tarefa tarefaExistente() {
        Tarefa tarefa = new Tarefa();
        tarefa.setEtapa(new Etapa());
        tarefa.setTitulo("Entregar atividade");
        return tarefa;
    }
}