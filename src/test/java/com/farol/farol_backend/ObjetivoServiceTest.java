package com.farol.farol_backend;

import com.farol.farol_backend.dto.ObjetivoCadastroDTO;
import com.farol.farol_backend.dto.ObjetivoRespostaDTO;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.OrigemCriacao;
import com.farol.farol_backend.model.PrioridadeObjetivo;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.ObjetivoService;
import com.farol.farol_backend.service.ai.PlanoLimiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ObjetivoServiceTest {

    @Mock
    private ObjetivoRepository objetivoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PlanoLimiteService planoLimiteService;

    private ObjetivoService objetivoService;

    @BeforeEach
    void setUp() {
        objetivoService = new ObjetivoService(objetivoRepository, usuarioRepository, planoLimiteService);
    }

    @Test
    @DisplayName("Deve cadastrar objetivo manual com sucesso dentro do limite de mapas")
    void deveCadastrarObjetivoManualComSucesso() {
        String email = "aluno@farol.local";
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 1L);
        usuario.setEmail(email);
        usuario.setEmailVerificado(true);

        ObjetivoCadastroDTO dto = new ObjetivoCadastroDTO();
        dto.setTitulo("Estudar Estruturas de Dados");
        dto.setDescricao("Listas, pilhas, filas e grafos");
        dto.setPrazo(LocalDate.now().plusMonths(2));
        dto.setPrioridade("ALTA");

        when(usuarioRepository.findByEmailForUpdate(email)).thenReturn(Optional.of(usuario));
        when(planoLimiteService.validarLimiteParaCriacao(usuario))
                .thenReturn(new PlanoLimiteService.InfoPlano("Freemium", false, 4));
        when(objetivoRepository.findByUsuarioOrderByOrdemAsc(usuario)).thenReturn(List.of());
        when(objetivoRepository.save(any(Objetivo.class))).thenAnswer(invocation -> {
            Objetivo obj = invocation.getArgument(0);
            ReflectionTestUtils.setField(obj, "id", 100L);
            return obj;
        });

        ObjetivoRespostaDTO resposta = objetivoService.cadastrarObjetivo(dto, email);

        assertNotNull(resposta);
        assertEquals(100L, resposta.getId());
        assertEquals("Estudar Estruturas de Dados", resposta.getTitulo());
        assertEquals("ALTA", resposta.getPrioridade());
        assertEquals("NAO_INICIADO", resposta.getStatus());

        InOrder inOrder = inOrder(usuarioRepository, planoLimiteService, objetivoRepository);
        inOrder.verify(usuarioRepository).findByEmailForUpdate(email);
        inOrder.verify(planoLimiteService).validarLimiteParaCriacao(usuario);
        inOrder.verify(objetivoRepository).save(argThat(obj ->
                obj.getOrigemCriacao() == OrigemCriacao.MANUAL &&
                obj.getUsuario().equals(usuario) &&
                "Estudar Estruturas de Dados".equals(obj.getTitulo())
        ));
    }

    @Test
    @DisplayName("Deve barrar criação manual quando usuário Freemium atingir o limite de 4 mapas ativos")
    void deveBarrarCriacaoManualQuandoLimiteFreemiumAtingido() {
        String email = "free@farol.local";
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 2L);
        usuario.setEmail(email);
        usuario.setEmailVerificado(true);

        ObjetivoCadastroDTO dto = new ObjetivoCadastroDTO();
        dto.setTitulo("Quinto Mapa");

        when(usuarioRepository.findByEmailForUpdate(email)).thenReturn(Optional.of(usuario));
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limite de mapas ativos atingido para o plano Freemium (4/4 mapas ativos)"))
                .when(planoLimiteService).validarLimiteParaCriacao(usuario);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> objetivoService.cadastrarObjetivo(dto, email)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Limite de mapas ativos atingido para o plano Freemium (4/4 mapas ativos)"));

        verify(objetivoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve barrar criação manual quando usuário Premium atingir o limite de 8 mapas ativos")
    void deveBarrarCriacaoManualQuandoLimitePremiumAtingido() {
        String email = "premium@farol.local";
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 3L);
        usuario.setEmail(email);
        usuario.setEmailVerificado(true);

        ObjetivoCadastroDTO dto = new ObjetivoCadastroDTO();
        dto.setTitulo("Nono Mapa");

        when(usuarioRepository.findByEmailForUpdate(email)).thenReturn(Optional.of(usuario));
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limite de mapas ativos atingido para o plano Premium (8/8 mapas ativos)"))
                .when(planoLimiteService).validarLimiteParaCriacao(usuario);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> objetivoService.cadastrarObjetivo(dto, email)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Limite de mapas ativos atingido para o plano Premium (8/8 mapas ativos)"));

        verify(objetivoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Atualizar mapa existente NÃO deve verificar nem consumir limite de mapas ativos")
    void atualizarMapaExistenteNaoDeveValidarLimite() {
        String email = "usuario@farol.local";
        Long objetivoId = 50L;

        Objetivo objetivoExistente = new Objetivo();
        ReflectionTestUtils.setField(objetivoExistente, "id", objetivoId);
        objetivoExistente.setTitulo("Título Antigo");
        objetivoExistente.setDescricao("Descrição Antiga");
        objetivoExistente.setStatus(StatusObjetivo.EM_ANDAMENTO);

        ObjetivoCadastroDTO dto = new ObjetivoCadastroDTO();
        dto.setTitulo("Título Atualizado");
        dto.setDescricao("Descrição Atualizada");
        dto.setPrioridade("BAIXA");
        dto.setPrazo(LocalDate.now().plusWeeks(3));

        when(objetivoRepository.findByIdAndUsuarioEmail(objetivoId, email))
                .thenReturn(Optional.of(objetivoExistente));
        when(objetivoRepository.save(any(Objetivo.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ObjetivoRespostaDTO resposta = objetivoService.atualizar(objetivoId, dto, email);

        assertNotNull(resposta);
        assertEquals("Título Atualizado", resposta.getTitulo());
        assertEquals("Descrição Atualizada", resposta.getDescricao());
        assertEquals("BAIXA", resposta.getPrioridade());

        // Confirma que nenhuma validação de limite foi chamada na edição
        verifyNoInteractions(planoLimiteService);
        verify(objetivoRepository).save(objetivoExistente);
    }

    @Test
    @DisplayName("Deve barrar criação manual quando usuário não confirmou o e-mail")
    void deveBarrarCriacaoManualQuandoEmailNaoVerificado() {
        String email = "nao_verificado@farol.local";
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 4L);
        usuario.setEmail(email);
        usuario.setEmailVerificado(false);

        ObjetivoCadastroDTO dto = new ObjetivoCadastroDTO();
        dto.setTitulo("Novo Mapa");

        when(usuarioRepository.findByEmailForUpdate(email)).thenReturn(Optional.of(usuario));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> objetivoService.cadastrarObjetivo(dto, email)
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Confirme seu e-mail antes de cadastrar objetivos"));
        verifyNoInteractions(planoLimiteService);
        verify(objetivoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve falhar com NOT_FOUND ao cadastrar objetivo com usuário inexistente")
    void deveFalharQuandoUsuarioNaoEncontrado() {
        String email = "fantasma@farol.local";
        when(usuarioRepository.findByEmailForUpdate(email)).thenReturn(Optional.empty());

        ObjetivoCadastroDTO dto = new ObjetivoCadastroDTO();
        dto.setTitulo("Objetivo");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> objetivoService.cadastrarObjetivo(dto, email)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(planoLimiteService);
        verify(objetivoRepository, never()).save(any());
    }
}
