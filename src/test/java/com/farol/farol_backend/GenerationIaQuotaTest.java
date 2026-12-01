package com.farol.farol_backend;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.MapaArvoreDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import com.farol.farol_backend.model.SolicitacaoIa;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.ai.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GenerationIaQuotaTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ObjetivoRepository objetivoRepository;
    @Mock
    private AiProviderManager aiProviderManager;
    @Mock
    private AiResponseValidator aiResponseValidator;
    @Mock
    private MapaPersistenceService mapaPersistenceService;
    @Mock
    private PlanoLimiteService planoLimiteService;
    @Mock
    private CotaIaService cotaIaService;

    private GenerationService generationService;

    @BeforeEach
    void setUp() {
        generationService = new GenerationService(
                usuarioRepository,
                objetivoRepository,
                aiProviderManager,
                aiResponseValidator,
                mapaPersistenceService,
                planoLimiteService,
                cotaIaService,
                "gemini-3.8-flash",
                false
        );
    }

    private SolicitacaoIa criarSolicitacaoMock(Long id) {
        SolicitacaoIa s = new SolicitacaoIa();
        ReflectionTestUtils.setField(s, "id", id);
        return s;
    }

    @Test
    @DisplayName("Deve barrar com HTTP 429 e não chamar IA quando a cota estiver esgotada")
    void deveBarrarQuandoCotaEsgotada() {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender IA", "Iniciante", null, 10, 8, null);

        when(cotaIaService.reservarCotaIa(eq("user@farol.local"), eq(request), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Você atingiu o limite mensal de 10 gerações..."));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> generationService.gerarMapa(request, "user@farol.local")
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        assertTrue(ex.getReason().contains("limite mensal de 10 gerações"));
        verifyNoInteractions(aiProviderManager);
        verifyNoInteractions(mapaPersistenceService);
    }

    @Test
    @DisplayName("Deve registrar falha liberando cota quando o provedor de IA falhar")
    void deveRegistrarFalhaQuandoProvedorIaFalhar() {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Rust", "Iniciante", null, 10, 8, null);
        SolicitacaoIa solicitacao = criarSolicitacaoMock(123L);

        when(cotaIaService.reservarCotaIa(eq("user@farol.local"), eq(request), any(), any()))
                .thenReturn(solicitacao);
        when(aiProviderManager.gerarMapaCompleto(request))
                .thenThrow(new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Timeout no provedor"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> generationService.gerarMapa(request, "user@farol.local")
        );

        assertEquals(HttpStatus.GATEWAY_TIMEOUT, ex.getStatusCode());
        verify(cotaIaService).registrarFalha(eq(123L), eq("Falha na geração do mapa."));
        verifyNoInteractions(mapaPersistenceService);
    }

    @Test
    void esgotarProvedoresAposMapasInvalidosLiberaCotaSemPersistir() {
        var request = new GerarMapaIaRequestDTO("Aprender Rust", "Iniciante", null, 10, 8, null);
        var gemini = mock(GeminiAiProvider.class);
        var nvidia = mock(NvidiaAiProvider.class);
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("chave-teste"));
        when(gemini.getModels()).thenReturn(List.of("modelo-gemini"));
        when(nvidia.estaDisponivel()).thenReturn(true);
        when(nvidia.getApiKeys()).thenReturn(List.of("chave-teste"));
        when(nvidia.getModels()).thenReturn(List.of("modelo-nvidia"));
        when(gemini.gerarMapaCompleto(eq(request), any(), any(), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        when(nvidia.gerarMapaCompleto(eq(request), any(), any(), any()))
                .thenReturn(new RespostaIaCompletaDTO(
                        new MapaIaResponseDTO("Trilha", null, null, List.of(), null),
                        2, 5, "modelo-nvidia", "NVIDIA", null));
        var validator = new AiResponseValidator(new tools.jackson.databind.ObjectMapper());
        var manager = new AiProviderManager(gemini, nvidia, null, null, false,
                "gemini,nvidia", 2, validator);
        var service = new GenerationService(usuarioRepository, objetivoRepository, manager, validator,
                mapaPersistenceService, planoLimiteService, cotaIaService, "modelo-gemini", false);
        when(cotaIaService.reservarCotaIa(eq("user@farol.local"), eq(request), any(), any()))
                .thenReturn(criarSolicitacaoMock(456L));

        assertThrows(AiTemporarilyUnavailableException.class, () -> service.gerarMapa(request, "user@farol.local"));
        verify(cotaIaService).registrarFalha(456L, "Falha na geração do mapa.");
        verifyNoInteractions(mapaPersistenceService);
    }

    @Test
    @DisplayName("Deve registrar falha liberando cota quando a resposta da IA for inválida")
    void deveRegistrarFalhaQuandoRespostaIaInvalida() {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Kotlin", "Iniciante", null, 10, 8, null);
        SolicitacaoIa solicitacao = criarSolicitacaoMock(124L);

        MapaIaResponseDTO mapaInvalido = new MapaIaResponseDTO("Titulo", "Desc", 30, List.of(), List.of());
        RespostaIaCompletaDTO respostaIa = new RespostaIaCompletaDTO(mapaInvalido, 100, 200, "gemini-3.8-flash", "Google", "{}");

        when(cotaIaService.reservarCotaIa(eq("user@farol.local"), eq(request), any(), any()))
                .thenReturn(solicitacao);
        when(aiProviderManager.gerarMapaCompleto(request)).thenReturn(respostaIa);
        when(aiResponseValidator.validarESanitizar(mapaInvalido, "Aprender Kotlin", false))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Árvore sem ilhas"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> generationService.gerarMapa(request, "user@farol.local")
        );

        assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatusCode());
        verify(cotaIaService).registrarFalha(eq(124L), contains("Resposta inválida"));
        verifyNoInteractions(mapaPersistenceService);
    }

    @Test
    @DisplayName("Deve registrar falha liberando cota quando a persistência do mapa falhar no banco")
    void deveRegistrarFalhaQuandoPersistenciaFalhar() {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender C#", "Iniciante", null, 10, 8, null);
        SolicitacaoIa solicitacao = criarSolicitacaoMock(125L);

        MapaIaResponseDTO mapaValido = new MapaIaResponseDTO("Trilha C#", "Desc", 30, List.of(), List.of());
        RespostaIaCompletaDTO respostaIa = new RespostaIaCompletaDTO(mapaValido, 250, 800, "gemini-3.8-flash", "Google", "{}");

        when(cotaIaService.reservarCotaIa(eq("user@farol.local"), eq(request), any(), any()))
                .thenReturn(solicitacao);
        when(aiProviderManager.gerarMapaCompleto(request)).thenReturn(respostaIa);
        when(aiResponseValidator.validarESanitizar(mapaValido, "Aprender C#", false)).thenReturn(mapaValido);

        when(mapaPersistenceService.persistirMapaGerado(any(), eq("user@farol.local"), eq(125L), eq(250), eq(800), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erro ao salvar etapas"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> generationService.gerarMapa(request, "user@farol.local")
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
        verify(cotaIaService).registrarFalha(eq(125L), contains("Falha na persistência"));
    }

    @Test
    @DisplayName("Deve completar fluxo com sucesso, persistindo o mapa e consolidando cota com tokens reais")
    void deveCompletarFluxoComSucessoEConsolidarCota() {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender TypeScript", "Iniciante", null, 10, 8, null);
        SolicitacaoIa solicitacao = criarSolicitacaoMock(126L);

        MapaIaResponseDTO mapa = new MapaIaResponseDTO("Trilha TS", "Desc", 30, List.of(), List.of());
        RespostaIaCompletaDTO respostaIa = new RespostaIaCompletaDTO(mapa, 320, 950, "gemini-3.8-flash", "Google", "{\"raw\":true}");

        MapaArvoreDTO arvoreEsperada = new MapaArvoreDTO(
                1L, "Trilha TS", "Desc", "NAO_INICIADO",
                LocalDate.now().plusDays(30), "MEDIA", List.of(), List.of(), null
        );

        when(cotaIaService.reservarCotaIa(eq("user@farol.local"), eq(request), any(), any()))
                .thenReturn(solicitacao);
        when(aiProviderManager.gerarMapaCompleto(request)).thenReturn(respostaIa);
        when(aiResponseValidator.validarESanitizar(mapa, "Aprender TypeScript", false)).thenReturn(mapa);
        when(mapaPersistenceService.persistirMapaGerado(mapa, "user@farol.local", 126L, 320, 950, "{\"raw\":true}"))
                .thenReturn(arvoreEsperada);

        MapaArvoreDTO resultado = generationService.gerarMapa(request, "user@farol.local");

        assertNotNull(resultado);
        assertEquals("Trilha TS", resultado.titulo());
        verify(cotaIaService, never()).registrarFalha(any(), any());
        verify(mapaPersistenceService).persistirMapaGerado(mapa, "user@farol.local", 126L, 320, 950, "{\"raw\":true}");
    }
}
