package com.farol.farol_backend;

import com.farol.farol_backend.model.LimitesPlano;
import com.farol.farol_backend.model.Plano;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.PlanoRepository;
import com.farol.farol_backend.service.ai.PlanoLimiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlanoLimiteServiceTest {

    @Mock
    private PlanoRepository planoRepository;

    @Mock
    private ObjetivoRepository objetivoRepository;

    private PlanoLimiteService planoLimiteService;

    @BeforeEach
    void setUp() {
        planoLimiteService = new PlanoLimiteService(planoRepository, objetivoRepository);
    }

    private Plano criarPlanoMock(Long id, String nome, BigDecimal preco, Integer maxObjetivos) {
        Plano plano = new Plano();
        plano.setId(id);
        plano.setNome(nome);
        plano.setPreco(preco);
        plano.setMoeda("BRL");
        plano.setAtivo(true);

        if (maxObjetivos != null) {
            LimitesPlano limites = new LimitesPlano();
            limites.setId(id);
            limites.setPlano(plano);
            limites.setMaxObjetivos(maxObjetivos);
            limites.setMaxSolicitacoesIaMes(10);
            limites.setMaxTokensIaMes(500000L);
            plano.setLimitesPlano(limites);
        }

        return plano;
    }

    @Test
    @DisplayName("Deve identificar usuário sem assinatura ativa como Freemium e obter limite do banco")
    void deveIdentificarFreemiumComLimiteDoBanco() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 1L);

        Plano freemium = criarPlanoMock(1L, "Freemium", BigDecimal.ZERO, 4);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(1L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(freemium));

        assertFalse(planoLimiteService.isPremium(usuario));
        assertEquals(4, planoLimiteService.obterLimiteMapasAtivos(usuario));

        PlanoLimiteService.InfoPlano info = planoLimiteService.obterInfoPlano(usuario);
        assertEquals("Freemium", info.nomePlano());
        assertEquals(4, info.limiteMapas());
        assertFalse(info.premium());
    }

    @Test
    @DisplayName("Deve identificar usuário com assinatura ativa como Premium e obter limite do banco")
    void deveIdentificarPremiumComAssinaturaAtivaELimiteDoBanco() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 2L);

        Plano premium = criarPlanoMock(2L, "PREMIUM MENSAL", new BigDecimal("14.90"), 8);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(2L)).thenReturn(Optional.of(premium));

        assertTrue(planoLimiteService.isPremium(usuario));
        assertEquals(8, planoLimiteService.obterLimiteMapasAtivos(usuario));

        PlanoLimiteService.InfoPlano info = planoLimiteService.obterInfoPlano(usuario);
        assertEquals("PREMIUM MENSAL", info.nomePlano());
        assertEquals(8, info.limiteMapas());
        assertTrue(info.premium());

        verify(planoRepository, never()).findByNomeIgnoreCaseAndAtivoTrue(any());
    }

    @Test
    @DisplayName("Deve tratar assinatura Premium expirada retornando ao plano Freemium com limite do banco")
    void deveTratarPremiumExpiradoComoFreemium() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 3L);

        Plano freemium = criarPlanoMock(1L, "Freemium", BigDecimal.ZERO, 4);

        // Assinatura expirada faz findPlanoPremiumAtivoPorUsuarioId retornar Optional.empty()
        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(3L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(freemium));

        PlanoLimiteService.InfoPlano info = planoLimiteService.obterInfoPlano(usuario);
        assertEquals("Freemium", info.nomePlano());
        assertEquals(4, info.limiteMapas());
        assertFalse(info.premium());
    }

    @Test
    @DisplayName("Deve lançar HTTP 500 quando plano padrão Freemium não for encontrado no banco")
    void deveLancarErro500QuandoPlanoFreemiumNaoExistirNoBanco() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 4L);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(4L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planoLimiteService.obterInfoPlano(usuario)
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Configuração do plano padrão não encontrada no sistema"));
    }

    @Test
    @DisplayName("Deve lançar HTTP 500 quando o plano existir mas não possuir limites configurados no banco")
    void deveLancarErro500QuandoPlanoNaoPossuirLimitesConfigurados() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 5L);

        Plano planoSemLimites = criarPlanoMock(1L, "Freemium", BigDecimal.ZERO, null);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(5L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(planoSemLimites));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planoLimiteService.obterInfoPlano(usuario)
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Configuração de limites do plano não encontrada no sistema"));
    }

    @Test
    @DisplayName("Falha no banco de dados deve lançar erro de serviço 500 e NUNCA rebaixar silenciosamente para Freemium")
    void falhaNoBancoDeveLancarErroDeServico() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 6L);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(6L))
                .thenThrow(new DataRetrievalFailureException("Conexão interrompida"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planoLimiteService.obterInfoPlano(usuario)
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Não foi possível verificar as permissões do plano"));
    }

    @Test
    @DisplayName("Freemium com menos de 4 mapas ativos deve passar na validação de limite")
    void freemiumComMenosDe4MapasDevePassar() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 7L);

        Plano freemium = criarPlanoMock(1L, "Freemium", BigDecimal.ZERO, 4);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(7L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(freemium));
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), eq(List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO))))
                .thenReturn(3L); // 3 mapas ativos de 4

        PlanoLimiteService.InfoPlano info = planoLimiteService.validarLimiteParaCriacao(usuario);

        assertNotNull(info);
        assertEquals("Freemium", info.nomePlano());
        assertEquals(4, info.limiteMapas());
    }

    @Test
    @DisplayName("Freemium com 4 mapas ativos tentando criar o 5º deve ser barrado com HTTP 400")
    void freemiumCom4MapasDeveSerBarradoAoCriarQuinto() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 8L);

        Plano freemium = criarPlanoMock(1L, "Freemium", BigDecimal.ZERO, 4);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(8L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(freemium));
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), eq(List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO))))
                .thenReturn(4L); // 4 mapas ativos

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planoLimiteService.validarLimiteParaCriacao(usuario)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Limite de mapas ativos atingido para o plano Freemium (4/4 mapas ativos)"));
    }

    @Test
    @DisplayName("Premium com menos de 8 mapas ativos deve passar na validação de limite")
    void premiumComMenosDe8MapasDevePassar() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 9L);

        Plano premium = criarPlanoMock(2L, "PREMIUM ANUAL", new BigDecimal("99.00"), 8);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(9L)).thenReturn(Optional.of(premium));
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), eq(List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO))))
                .thenReturn(7L); // 7 mapas ativos de 8

        PlanoLimiteService.InfoPlano info = planoLimiteService.validarLimiteParaCriacao(usuario);

        assertNotNull(info);
        assertEquals("PREMIUM ANUAL", info.nomePlano());
        assertEquals(8, info.limiteMapas());
        assertTrue(info.premium());
    }

    @Test
    @DisplayName("Premium com 8 mapas ativos tentando criar o 9º deve ser barrado com HTTP 400")
    void premiumCom8MapasDeveSerBarradoAoCriarNono() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 10L);

        Plano premium = criarPlanoMock(2L, "PREMIUM MENSAL", new BigDecimal("14.90"), 8);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(10L)).thenReturn(Optional.of(premium));
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), eq(List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO))))
                .thenReturn(8L); // 8 mapas ativos

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> planoLimiteService.validarLimiteParaCriacao(usuario)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Limite de mapas ativos atingido para o plano PREMIUM MENSAL (8/8 mapas ativos)"));
    }

    @Test
    @DisplayName("Mapas concluídos e cancelados devem ser ignorados na contagem de ativos")
    void mapasConcluidosECanceladosFicamForaDaContagem() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 11L);

        Plano freemium = criarPlanoMock(1L, "Freemium", BigDecimal.ZERO, 4);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(11L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(freemium));
        // Retorna 2 ativos (mesmo que o usuário tenha 10 mapas totais com 8 concluídos/cancelados)
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), eq(List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO))))
                .thenReturn(2L);

        PlanoLimiteService.InfoPlano info = planoLimiteService.validarLimiteParaCriacao(usuario);
        assertEquals(4, info.limiteMapas());
        verify(objetivoRepository).countByUsuarioAndStatusNotIn(eq(usuario), eq(List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO)));
    }

    @Test
    @DisplayName("validarLimiteParaCriacao deve consultar o plano uma única vez")
    void deveConsultarPlanoUmaUnicaVez() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 12L);

        Plano freemium = criarPlanoMock(1L, "Freemium", BigDecimal.ZERO, 4);

        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(12L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(freemium));
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), any())).thenReturn(1L);

        planoLimiteService.validarLimiteParaCriacao(usuario);

        // Verifica que a query no banco para verificar plano foi chamada estritamente 1 vez
        verify(planoRepository, times(1)).findPlanoPremiumAtivoPorUsuarioId(12L);
        verify(planoRepository, times(1)).findByNomeIgnoreCaseAndAtivoTrue("Freemium");
    }
}
