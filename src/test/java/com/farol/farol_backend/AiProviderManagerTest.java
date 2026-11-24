package com.farol.farol_backend;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.service.ai.AiProviderManager;
import com.farol.farol_backend.service.ai.AiRateLimitException;
import com.farol.farol_backend.service.ai.GeminiAiProvider;
import com.farol.farol_backend.service.ai.MockAiProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiProviderManagerTest {

    @Mock
    private GeminiAiProvider geminiAiProvider;

    @Mock
    private MockAiProvider mockAiProvider;

    private GerarMapaIaRequestDTO request;
    private MapaIaResponseDTO mapaMock;
    private MapaIaResponseDTO mapaGemini;

    @BeforeEach
    void setUp() {
        request = new GerarMapaIaRequestDTO("Aprender Docker", "Iniciante", null, 10, 8, null);
        mapaMock = new MapaIaResponseDTO("Trilha Mock", "Desc Mock", 30, List.of(), List.of());
        mapaGemini = new MapaIaResponseDTO("Trilha Gemini", "Desc Gemini", 45, List.of(), List.of());
    }

    @Test
    @DisplayName("Cenário 1: Se mock-enabled=true, deve utilizar exclusivamente o MockAiProvider mesmo com Gemini disponível")
    void deveUtilizarExclusivamenteMockQuandoHabilitado() {
        AiProviderManager manager = new AiProviderManager(geminiAiProvider, mockAiProvider, true);

        when(mockAiProvider.gerarMapa(request)).thenReturn(mapaMock);

        MapaIaResponseDTO resultado = manager.gerarMapa(request);

        assertNotNull(resultado);
        assertEquals("Trilha Mock", resultado.titulo());
        verify(mockAiProvider, times(1)).gerarMapa(request);
        verifyNoInteractions(geminiAiProvider);
    }

    @Test
    @DisplayName("Cenário 2: Se mock-enabled=false e chave Gemini configurada, deve utilizar o GeminiAiProvider")
    void deveUtilizarGeminiQuandoMockDesabilitadoEChavePresente() {
        AiProviderManager manager = new AiProviderManager(geminiAiProvider, mockAiProvider, false);

        when(geminiAiProvider.estaDisponivel()).thenReturn(true);
        when(geminiAiProvider.gerarMapa(request)).thenReturn(mapaGemini);

        MapaIaResponseDTO resultado = manager.gerarMapa(request);

        assertNotNull(resultado);
        assertEquals("Trilha Gemini", resultado.titulo());
        verify(geminiAiProvider, times(1)).gerarMapa(request);
        verifyNoInteractions(mockAiProvider);
    }

    @Test
    @DisplayName("Cenário 3: Se mock-enabled=false e chave ausente, deve retornar 503 e NÃO utilizar o Mock automaticamente")
    void deveRetornarErroDeConfiguracaoQuandoChaveAusenteEMockDesabilitado() {
        AiProviderManager manager = new AiProviderManager(geminiAiProvider, mockAiProvider, false);

        when(geminiAiProvider.estaDisponivel()).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> manager.gerarMapa(request)
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        assertTrue(ex.getReason().contains("não está configurado"));
        verify(geminiAiProvider, times(1)).estaDisponivel();
        verify(geminiAiProvider, never()).gerarMapa(any());
        verifyNoInteractions(mockAiProvider);
    }

    @Test
    @DisplayName("HTTP 429: Deve reintentar quando Retry-After for curto (<= 5s) e obter sucesso")
    void deveReintentarComSucessoQuandoRetryAfterCurto() {
        AiProviderManager manager = new AiProviderManager(geminiAiProvider, mockAiProvider, false);

        when(geminiAiProvider.estaDisponivel()).thenReturn(true);
        when(geminiAiProvider.gerarMapa(request))
                .thenThrow(new AiRateLimitException("Cota atingida", 1L))
                .thenReturn(mapaGemini);

        MapaIaResponseDTO resultado = manager.gerarMapa(request);

        assertNotNull(resultado);
        assertEquals("Trilha Gemini", resultado.titulo());
        verify(geminiAiProvider, times(2)).gerarMapa(request);
        verifyNoInteractions(mockAiProvider);
    }

    @Test
    @DisplayName("HTTP 429: NÃO deve reintentar quando Retry-After for alto (> 5s) para não travar a thread")
    void naoDeveReintentarQuandoRetryAfterMuitoAlto() {
        AiProviderManager manager = new AiProviderManager(geminiAiProvider, mockAiProvider, false);

        when(geminiAiProvider.estaDisponivel()).thenReturn(true);
        when(geminiAiProvider.gerarMapa(request))
                .thenThrow(new AiRateLimitException("Cota atingida", 60L));

        AiRateLimitException ex = assertThrows(
                AiRateLimitException.class,
                () -> manager.gerarMapa(request)
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        assertEquals(60L, ex.getRetryAfterSeconds());
        verify(geminiAiProvider, times(1)).gerarMapa(request);
        verifyNoInteractions(mockAiProvider);
    }

    @Test
    @DisplayName("HTTP 429: Deve reintentar após tempo padrão se Retry-After for nulo e lançar erro se 2ª falhar")
    void deveReintentarComPadraoQuandoSemRetryAfterEFalhar() {
        AiProviderManager manager = new AiProviderManager(geminiAiProvider, mockAiProvider, false);

        when(geminiAiProvider.estaDisponivel()).thenReturn(true);
        when(geminiAiProvider.gerarMapa(request))
                .thenThrow(new AiRateLimitException("Cota atingida", null))
                .thenThrow(new AiRateLimitException("Cota ainda atingida", null));

        AiRateLimitException ex = assertThrows(
                AiRateLimitException.class,
                () -> manager.gerarMapa(request)
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        verify(geminiAiProvider, times(2)).gerarMapa(request);
        verifyNoInteractions(mockAiProvider);
    }
}
