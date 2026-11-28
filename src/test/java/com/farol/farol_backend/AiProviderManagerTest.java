package com.farol.farol_backend;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import com.farol.farol_backend.service.ai.AiNotConfiguredException;
import com.farol.farol_backend.service.ai.AiProviderManager;
import com.farol.farol_backend.service.ai.AiRateLimitException;
import com.farol.farol_backend.service.ai.AiTemporarilyUnavailableException;
import com.farol.farol_backend.service.ai.GeminiAiProvider;
import com.farol.farol_backend.service.ai.MockAiProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiProviderManagerTest {
    @Mock private GeminiAiProvider gemini;
    @Mock private MockAiProvider mock;

    private final GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Docker", "Iniciante", null, 10, 8, null);
    private final MapaIaResponseDTO mapa = new MapaIaResponseDTO("Trilha Gemini", "Desc", 45, List.of(), List.of());

    @Test
    void mockEnabledContinuesToUseOnlyMock() {
        AiProviderManager manager = new AiProviderManager(gemini, mock, true);
        when(mock.gerarMapa(request)).thenReturn(mapa);

        assertEquals("Trilha Gemini", manager.gerarMapa(request).titulo());
        verify(mock).gerarMapa(request);
        verifyNoInteractions(gemini);
    }

    @Test
    void usesConfiguredGeminiKeyAndModel() {
        configureGemini();
        AiProviderManager manager = new AiProviderManager(gemini, mock, false);
        when(gemini.gerarMapaCompleto(eq(request), eq("key-1"), eq("model-1"), any(Duration.class))).thenReturn(completa());

        assertEquals("Trilha Gemini", manager.gerarMapa(request).titulo());
        verify(gemini).gerarMapaCompleto(eq(request), eq("key-1"), eq("model-1"), any(Duration.class));
        verifyNoInteractions(mock);
    }

    @Test
    void missingGeminiKeyDoesNotAutomaticallyEnableMock() {
        AiProviderManager manager = new AiProviderManager(gemini, mock, false);
        when(gemini.estaDisponivel()).thenReturn(false);

        assertThrows(AiNotConfiguredException.class, () -> manager.gerarMapa(request));
        verify(gemini, never()).gerarMapaCompleto(any(), any(), any(), any(Duration.class));
        verifyNoInteractions(mock);
    }

    @Test
    void shortRetryAfterIsRespectedBeforeNextConfiguredKey() {
        configureGemini();
        AiProviderManager manager = new AiProviderManager(gemini, mock, false);
        when(gemini.getApiKeys()).thenReturn(List.of("key-1", "key-2"));
        when(gemini.gerarMapaCompleto(eq(request), eq("key-1"), eq("model-1"), any(Duration.class)))
                .thenThrow(new AiRateLimitException("Rate limited", 1L));
        when(gemini.gerarMapaCompleto(eq(request), eq("key-2"), eq("model-1"), any(Duration.class))).thenReturn(completa());

        assertEquals("Trilha Gemini", manager.gerarMapa(request).titulo());
        verify(gemini).gerarMapaCompleto(eq(request), eq("key-1"), eq("model-1"), any(Duration.class));
        verify(gemini).gerarMapaCompleto(eq(request), eq("key-2"), eq("model-1"), any(Duration.class));
    }

    @Test
    void longRetryAfterDoesNotBlockOrRepeatSameConfiguration() {
        configureGemini();
        AiProviderManager manager = new AiProviderManager(gemini, mock, false);
        when(gemini.gerarMapaCompleto(eq(request), eq("key-1"), eq("model-1"), any(Duration.class)))
                .thenThrow(new AiRateLimitException("Rate limited", 60L));

        assertThrows(AiTemporarilyUnavailableException.class, () -> manager.gerarMapa(request));
        verify(gemini, times(1)).gerarMapaCompleto(eq(request), eq("key-1"), eq("model-1"), any(Duration.class));
    }

    @Test
    void missingRetryAfterRotatesToNextKeyOnce() {
        configureGemini();
        AiProviderManager manager = new AiProviderManager(gemini, mock, false);
        when(gemini.getApiKeys()).thenReturn(List.of("key-1", "key-2"));
        when(gemini.gerarMapaCompleto(eq(request), eq("key-1"), eq("model-1"), any(Duration.class)))
                .thenThrow(new AiRateLimitException("Rate limited", null));
        when(gemini.gerarMapaCompleto(eq(request), eq("key-2"), eq("model-1"), any(Duration.class)))
                .thenThrow(new AiRateLimitException("Rate limited", null));

        assertThrows(AiTemporarilyUnavailableException.class, () -> manager.gerarMapa(request));
        verify(gemini).gerarMapaCompleto(eq(request), eq("key-1"), eq("model-1"), any(Duration.class));
        verify(gemini).gerarMapaCompleto(eq(request), eq("key-2"), eq("model-1"), any(Duration.class));
    }

    private RespostaIaCompletaDTO completa() {
        return new RespostaIaCompletaDTO(mapa, 0, 0, "model-1", "Google", null);
    }

    private void configureGemini() {
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("key-1"));
        when(gemini.getModels()).thenReturn(List.of("model-1"));
    }
}
