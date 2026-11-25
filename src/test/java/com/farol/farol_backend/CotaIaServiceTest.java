package com.farol.farol_backend;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.ModeloIaRepository;
import com.farol.farol_backend.repository.ProvedorIaRepository;
import com.farol.farol_backend.repository.SolicitacaoIaRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.ai.CotaIaService;
import com.farol.farol_backend.service.ai.PlanoLimiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CotaIaServiceTest {

    @Mock
    private PlanoLimiteService planoLimiteService;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private SolicitacaoIaRepository solicitacaoIaRepository;
    @Mock
    private ModeloIaRepository modeloIaRepository;
    @Mock
    private ProvedorIaRepository provedorIaRepository;

    private CotaIaService cotaIaService;

    @BeforeEach
    void setUp() {
        cotaIaService = new CotaIaService(
                planoLimiteService,
                usuarioRepository,
                solicitacaoIaRepository,
                modeloIaRepository,
                provedorIaRepository
        );
    }

    private Usuario criarUsuarioMock(Long id, String email, boolean verificado) {
        Usuario u = new Usuario();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail(email);
        u.setEmailVerificado(verificado);
        return u;
    }

    @Test
    @DisplayName("Deve permitir reserva de cota quando usuário Freemium estiver dentro do limite")
    void devePermitirReservaDentroDaCotaFreemium() {
        Usuario usuario = criarUsuarioMock(1L, "free@farol.local", true);
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Java", "Iniciante", null, 10, 8, null);

        PlanoLimiteService.InfoPlano plano = new PlanoLimiteService.InfoPlano("Freemium", false, 4, 10, 500000L);
        when(usuarioRepository.findByEmailForUpdate("free@farol.local")).thenReturn(Optional.of(usuario));
        when(planoLimiteService.obterInfoPlano(usuario)).thenReturn(plano);

        // 3 solicitações já feitas no mês corrente, 12000 tokens consumidos
        when(solicitacaoIaRepository.countSolicitacoesNoPeriodo(eq(1L), any(), any(), any())).thenReturn(3L);
        when(solicitacaoIaRepository.sumTokensNoPeriodo(eq(1L), any(), any(), any())).thenReturn(12000L);

        ProvedorIa provedor = new ProvedorIa("Google");
        ModeloIa modelo = new ModeloIa(provedor, "gemini-3.8-flash");
        when(modeloIaRepository.findByNomeModeloIgnoreCase("gemini-3.8-flash")).thenReturn(Optional.of(modelo));

        when(solicitacaoIaRepository.save(any(SolicitacaoIa.class))).thenAnswer(invocation -> {
            SolicitacaoIa s = invocation.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 100L);
            return s;
        });

        SolicitacaoIa resultado = cotaIaService.reservarCotaIa("free@farol.local", request, "gemini-3.8-flash", "Google");

        assertNotNull(resultado);
        assertEquals(StatusSolicitacaoIa.PROCESSANDO, resultado.getStatus());
        assertEquals(5000, resultado.getTokensSaida()); // Reserva de tokens
        assertEquals(0, resultado.getTokensEntrada());
        verify(solicitacaoIaRepository).save(any(SolicitacaoIa.class));
    }

    @Test
    @DisplayName("Deve barrar com HTTP 429 quando limite de 10 gerações do Freemium for atingido")
    void deveBarrarQuandoLimiteGeracoesFreemiumAtingido() {
        Usuario usuario = criarUsuarioMock(1L, "free@farol.local", true);
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Python", "Iniciante", null, 10, 8, null);

        PlanoLimiteService.InfoPlano plano = new PlanoLimiteService.InfoPlano("Freemium", false, 4, 10, 500000L);
        when(usuarioRepository.findByEmailForUpdate("free@farol.local")).thenReturn(Optional.of(usuario));
        when(planoLimiteService.obterInfoPlano(usuario)).thenReturn(plano);

        // Usuário já possui 10 solicitações no mês
        when(solicitacaoIaRepository.countSolicitacoesNoPeriodo(eq(1L), any(), any(), any())).thenReturn(10L);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> cotaIaService.reservarCotaIa("free@farol.local", request, "gemini-3.8-flash", "Google")
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Você atingiu o limite mensal de 10 gerações de mapa por inteligência artificial do seu plano Freemium"));
        assertTrue(ex.getReason().contains("Sua cota será renovada no próximo ciclo"));
        verify(solicitacaoIaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve permitir até 100 gerações para usuário Premium Mensal e barrar na 101ª")
    void devePermitirAte100GeracoesParaPremiumEBarrarAcima() {
        Usuario usuario = criarUsuarioMock(2L, "premium@farol.local", true);
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender React", "Avançado", null, 10, 8, null);

        PlanoLimiteService.InfoPlano plano = new PlanoLimiteService.InfoPlano("PREMIUM MENSAL", true, 8, 100, 5000000L);
        when(usuarioRepository.findByEmailForUpdate("premium@farol.local")).thenReturn(Optional.of(usuario));
        when(planoLimiteService.obterInfoPlano(usuario)).thenReturn(plano);

        // Usuário já possui 100 solicitações no mês
        when(solicitacaoIaRepository.countSolicitacoesNoPeriodo(eq(2L), any(), any(), any())).thenReturn(100L);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> cotaIaService.reservarCotaIa("premium@farol.local", request, "gemini-3.8-flash", "Google")
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Você atingiu o limite mensal de 100 gerações de mapa por inteligência artificial do seu plano PREMIUM MENSAL"));
    }

    @Test
    @DisplayName("Deve barrar com HTTP 429 quando limite de tokens for ultrapassado pela reserva")
    void deveBarrarQuandoLimiteTokensAtingido() {
        Usuario usuario = criarUsuarioMock(3L, "free@farol.local", true);
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Docker", "Iniciante", null, 10, 8, null);

        PlanoLimiteService.InfoPlano plano = new PlanoLimiteService.InfoPlano("Freemium", false, 4, 10, 500000L);
        when(usuarioRepository.findByEmailForUpdate("free@farol.local")).thenReturn(Optional.of(usuario));
        when(planoLimiteService.obterInfoPlano(usuario)).thenReturn(plano);

        // 8 solicitações feitas, mas já consumiu 496.000 tokens. A nova reserva (5.000) ultrapassa 500.000
        when(solicitacaoIaRepository.countSolicitacoesNoPeriodo(eq(3L), any(), any(), any())).thenReturn(8L);
        when(solicitacaoIaRepository.sumTokensNoPeriodo(eq(3L), any(), any(), any())).thenReturn(496000L);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> cotaIaService.reservarCotaIa("free@farol.local", request, "gemini-3.8-flash", "Google")
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Você atingiu o limite mensal de tokens de inteligência artificial do seu plano Freemium"));
        assertTrue(ex.getReason().contains("Sua cota será renovada no próximo ciclo"));
    }

    @Test
    @DisplayName("Solicitações com status PROCESSANDO devem reservar cota e impedir ultrapassagem concorrente")
    void solicitacoesProcessandoDevemReservarCota() {
        Usuario usuario = criarUsuarioMock(4L, "usuario@farol.local", true);
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Go", "Iniciante", null, 10, 8, null);

        PlanoLimiteService.InfoPlano plano = new PlanoLimiteService.InfoPlano("Freemium", false, 4, 10, 500000L);
        when(usuarioRepository.findByEmailForUpdate("usuario@farol.local")).thenReturn(Optional.of(usuario));
        when(planoLimiteService.obterInfoPlano(usuario)).thenReturn(plano);

        // 9 CONCLUIDA + 1 PROCESSANDO = 10 ativas no período
        when(solicitacaoIaRepository.countSolicitacoesNoPeriodo(eq(4L), any(), any(), any())).thenReturn(10L);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> cotaIaService.reservarCotaIa("usuario@farol.local", request, "gemini-3.8-flash", "Google")
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        ArgumentCaptor<List<StatusSolicitacaoIa>> captor = ArgumentCaptor.forClass(List.class);
        verify(solicitacaoIaRepository).countSolicitacoesNoPeriodo(eq(4L), captor.capture(), any(), any());
        assertTrue(captor.getValue().contains(StatusSolicitacaoIa.PROCESSANDO));
        assertTrue(captor.getValue().contains(StatusSolicitacaoIa.CONCLUIDA));
    }

    @Test
    @DisplayName("Deve registrar falha liberando reserva sem debitar geração concluída")
    void deveRegistrarFalhaLiberandoReserva() {
        SolicitacaoIa solicitacao = new SolicitacaoIa();
        ReflectionTestUtils.setField(solicitacao, "id", 50L);
        solicitacao.setStatus(StatusSolicitacaoIa.PROCESSANDO);
        solicitacao.setTokensSaida(5000);

        when(solicitacaoIaRepository.findById(50L)).thenReturn(Optional.of(solicitacao));

        cotaIaService.registrarFalha(50L, "Timeout no provedor Gemini");

        assertEquals(StatusSolicitacaoIa.FALHOU, solicitacao.getStatus());
        assertEquals(0, solicitacao.getTokensEntrada());
        assertEquals(0, solicitacao.getTokensSaida());
        assertNotNull(solicitacao.getConcluidaEm());
        assertTrue(solicitacao.getResposta().contains("Timeout no provedor Gemini"));
        verify(solicitacaoIaRepository).save(solicitacao);
    }

    @Test
    @DisplayName("Deve concluir solicitação consolidando tokens reais da API")
    void deveConcluirSolicitacaoConsolidandoTokensReais() {
        SolicitacaoIa solicitacao = new SolicitacaoIa();
        ReflectionTestUtils.setField(solicitacao, "id", 60L);
        solicitacao.setStatus(StatusSolicitacaoIa.PROCESSANDO);
        solicitacao.setTokensSaida(5000); // Reserva inicial

        when(solicitacaoIaRepository.findById(60L)).thenReturn(Optional.of(solicitacao));

        cotaIaService.concluirSolicitacao(60L, 520, 1850, "{\"titulo\":\"Trilha Concluida\"}");

        assertEquals(StatusSolicitacaoIa.CONCLUIDA, solicitacao.getStatus());
        assertEquals(520, solicitacao.getTokensEntrada());
        assertEquals(1850, solicitacao.getTokensSaida());
        assertEquals(2370, solicitacao.getTotalTokens());
        assertNotNull(solicitacao.getConcluidaEm());
        assertEquals("{\"titulo\":\"Trilha Concluida\"}", solicitacao.getResposta());
        verify(solicitacaoIaRepository).save(solicitacao);
    }

    @Test
    @DisplayName("Deve barrar usuário com e-mail não verificado antes de criar reserva")
    void deveBarrarUsuarioComEmailNaoVerificado() {
        Usuario usuario = criarUsuarioMock(7L, "naoverificado@farol.local", false);
        when(usuarioRepository.findByEmailForUpdate("naoverificado@farol.local")).thenReturn(Optional.of(usuario));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender C++", "Iniciante", null, 10, 8, null);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> cotaIaService.reservarCotaIa("naoverificado@farol.local", request, "gemini-3.8-flash", "Google")
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(solicitacaoIaRepository);
    }
}
