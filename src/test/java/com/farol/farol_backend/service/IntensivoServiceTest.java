package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.IntensivoDTO;
import com.farol.farol_backend.model.Tarefa;
import com.farol.farol_backend.repository.TarefaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IntensivoServiceTest {

    @Mock
    private TarefaRepository tarefaRepository;

    private IntensivoService intensivoService;

    private final String email = "usuario@farol.com";
    private final LocalDate hoje = LocalDate.of(2026, 11, 28); // Sábado

    @BeforeEach
    void setUp() {
        intensivoService = new IntensivoService(tarefaRepository);
    }

    private Tarefa criarTarefaConcluida(LocalDateTime concluidaEm) {
        Tarefa t = new Tarefa();
        t.setConcluida(true);
        t.setConcluidaEm(concluidaEm);
        return t;
    }

    @Test
    @DisplayName("Usuário sem tarefas concluídas deve ter intensivo 0 e nível de luz 0")
    void usuarioSemTarefas() {
        when(tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email)).thenReturn(List.of());

        IntensivoDTO resultado = intensivoService.calcularIntensivoParaData(email, hoje);

        assertEquals(0, resultado.intensivoAtual());
        assertEquals(0, resultado.recordePessoal());
        assertFalse(resultado.concluiuHoje());
        assertEquals(0, resultado.nivelLuz());
        assertNotNull(resultado.mensagem());
        assertEquals(7, resultado.ultimos7Dias().size());
        assertEquals("pendente_hoje", resultado.ultimos7Dias().get(6).status());
    }

    @Test
    @DisplayName("Primeira tarefa concluída hoje deve iniciar intensivo em 1 dia e nível 1 de luz")
    void primeiraTarefaConcluidaHoje() {
        List<Tarefa> tarefas = List.of(
                criarTarefaConcluida(hoje.atTime(0, 15))
        );
        when(tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email)).thenReturn(tarefas);

        IntensivoDTO resultado = intensivoService.calcularIntensivoParaData(email, hoje);

        assertEquals(1, resultado.intensivoAtual());
        assertEquals(1, resultado.recordePessoal());
        assertTrue(resultado.concluiuHoje());
        assertEquals(1, resultado.nivelLuz());
        assertEquals("concluido", resultado.ultimos7Dias().get(6).status());
    }

    @Test
    void repetirConclusaoMantemDataOriginal() {
        LocalDateTime original = hoje.minusDays(1).atTime(23, 45);
        Tarefa tarefa = criarTarefaConcluida(original);

        tarefa.setConcluida(true);
        assertEquals(original, tarefa.getConcluidaEm());

        tarefa.setConcluida(false);
        assertNull(tarefa.getConcluidaEm());
    }

    @Test
    @DisplayName("Múltiplas tarefas concluídas no mesmo dia contam como apenas 1 dia de intensivo")
    void multiplasTarefasNoMesmoDia() {
        List<Tarefa> tarefas = List.of(
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 28, 9, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 28, 14, 30)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 28, 20, 15))
        );
        when(tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email)).thenReturn(tarefas);

        IntensivoDTO resultado = intensivoService.calcularIntensivoParaData(email, hoje);

        assertEquals(1, resultado.intensivoAtual());
        assertEquals(1, resultado.recordePessoal());
        assertTrue(resultado.concluiuHoje());
    }

    @Test
    @DisplayName("Dias consecutivos aumentam o intensivo e progridem o nível de luz")
    void diasConsecutivos() {
        // Concluiu nos dias 25, 26, 27 e 28
        List<Tarefa> tarefas = List.of(
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 25, 11, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 26, 12, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 27, 15, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 28, 18, 0))
        );
        when(tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email)).thenReturn(tarefas);

        IntensivoDTO resultado = intensivoService.calcularIntensivoParaData(email, hoje);

        assertEquals(4, resultado.intensivoAtual());
        assertEquals(4, resultado.recordePessoal());
        assertTrue(resultado.concluiuHoje());
        assertEquals(2, resultado.nivelLuz()); // 3 a 6 dias = Nível 2
        assertTrue(resultado.marcos().stream().anyMatch(m -> m.dias() == 3 && m.desbloqueado()));
    }

    @Test
    @DisplayName("Se concluiu ontem mas ainda não concluiu hoje, sequência continua ativa")
    void concluiuOntemMasAindaNaoHoje() {
        // Concluiu nos dias 26 e 27, hoje é 28
        List<Tarefa> tarefas = List.of(
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 26, 10, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 27, 10, 0))
        );
        when(tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email)).thenReturn(tarefas);

        IntensivoDTO resultado = intensivoService.calcularIntensivoParaData(email, hoje);

        assertEquals(2, resultado.intensivoAtual(), "Sequência deve ser 2 dias pois ontem foi concluído");
        assertFalse(resultado.concluiuHoje());
        assertEquals("pendente_hoje", resultado.ultimos7Dias().get(6).status());
        assertEquals("concluido", resultado.ultimos7Dias().get(5).status());
    }

    @Test
    @DisplayName("Dia sem tarefa interrompe a sequência e preserva o recorde pessoal histórico")
    void sequenciaInterrompidaPreservaRecorde() {
        // Concluiu uma sequência de 5 dias no passado (10 a 14 de novembro)
        // Ficou sem concluir nos dias seguintes
        // Voltou a concluir apenas hoje (dia 28)
        List<Tarefa> tarefas = List.of(
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 10, 10, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 11, 10, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 12, 10, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 13, 10, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 14, 10, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 28, 10, 0))
        );
        when(tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email)).thenReturn(tarefas);

        IntensivoDTO resultado = intensivoService.calcularIntensivoParaData(email, hoje);

        assertEquals(1, resultado.intensivoAtual(), "Nova sequência após interrupção deve ser 1");
        assertEquals(5, resultado.recordePessoal(), "Recorde de 5 dias deve ser preservado");
        assertTrue(resultado.concluiuHoje());
    }

    @Test
    @DisplayName("Reversão de tarefa recalcula o intensivo imediatamente")
    void reversaoDeTarefa() {
        // Cenário 1: Concluiu hoje
        List<Tarefa> tarefasAntes = List.of(
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 27, 10, 0)),
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 28, 10, 0))
        );
        when(tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email)).thenReturn(tarefasAntes);
        IntensivoDTO antes = intensivoService.calcularIntensivoParaData(email, hoje);
        assertEquals(2, antes.intensivoAtual());
        assertTrue(antes.concluiuHoje());

        // Cenário 2: Tarefa de hoje foi revertida (desmarcada) -> concluidaEm virou null e foi excluída da query
        List<Tarefa> tarefasDepois = List.of(
                criarTarefaConcluida(LocalDateTime.of(2026, 11, 27, 10, 0))
        );
        when(tarefaRepository.findTarefasConcluidasPorUsuarioEmail(email)).thenReturn(tarefasDepois);
        IntensivoDTO depois = intensivoService.calcularIntensivoParaData(email, hoje);
        assertFalse(depois.concluiuHoje());
        assertEquals(1, depois.intensivoAtual(), "Sequência passa a ser 1 dia (de ontem)");
    }

    @Test
    @DisplayName("Níveis de luz progridem conforme os marcos de dias")
    void progressaoNiveisLuz() {
        assertEquals(0, intensivoService.calcularNivelLuz(0));
        assertEquals(1, intensivoService.calcularNivelLuz(1));
        assertEquals(1, intensivoService.calcularNivelLuz(2));
        assertEquals(2, intensivoService.calcularNivelLuz(3));
        assertEquals(2, intensivoService.calcularNivelLuz(6));
        assertEquals(3, intensivoService.calcularNivelLuz(7));
        assertEquals(3, intensivoService.calcularNivelLuz(13));
        assertEquals(4, intensivoService.calcularNivelLuz(14));
        assertEquals(4, intensivoService.calcularNivelLuz(29));
        assertEquals(5, intensivoService.calcularNivelLuz(30));
        assertEquals(5, intensivoService.calcularNivelLuz(100));
        assertEquals(5, intensivoService.calcularNivelLuz(365));
    }
}
