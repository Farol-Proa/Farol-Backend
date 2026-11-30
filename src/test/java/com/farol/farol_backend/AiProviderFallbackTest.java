package com.farol.farol_backend;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import com.farol.farol_backend.service.ai.*;
import com.farol.farol_backend.controller.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AiProviderFallbackTest {
    private final GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Java", "Iniciante", null, 10, 8, null);
    private final MapaIaResponseDTO mapa = new MapaIaResponseDTO("Java", "Trilha", 30,
            List.of(island("a"), island("b")), List.of(new MapaIaResponseDTO.ConexaoIaDTO("a", "b")));

    private static MapaIaResponseDTO.IlhaIaDTO island(String id) {
        return new MapaIaResponseDTO.IlhaIaDTO(id, id, "desc", 0, 10.0, 10.0, null, List.of(), List.of());
    }

    @Test
    void gemini503FallsThroughToNvidia() {
        GeminiAiProvider gemini = mock(GeminiAiProvider.class);
        NvidiaAiProvider nvidia = mock(NvidiaAiProvider.class);
        OpenRouterAiProvider openrouter = mock(OpenRouterAiProvider.class);
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("g-key"));
        when(gemini.getModels()).thenReturn(List.of("g-model"));
        when(gemini.gerarMapaCompleto(eq(request), eq("g-key"), eq("g-model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "upstream"));
        when(nvidia.estaDisponivel()).thenReturn(true);
        when(nvidia.getApiKeys()).thenReturn(List.of("n-key"));
        when(nvidia.getModels()).thenReturn(List.of("n-model"));
        when(nvidia.gerarMapaCompleto(eq(request), eq("n-key"), eq("n-model"), any(Duration.class)))
                .thenReturn(new RespostaIaCompletaDTO(mapa, 12, 8, "n-model", "NVIDIA", null));

        RespostaIaCompletaDTO result = manager(gemini, nvidia, openrouter, "gemini,nvidia").gerarMapaCompleto(request);
        assertEquals("NVIDIA", result.provedor());
        assertEquals("n-model", result.modelo());
        verify(nvidia).gerarMapaCompleto(eq(request), eq("n-key"), eq("n-model"), any(Duration.class));
    }

    @Test
    void http410GoneFallsThroughToNextProvider() {
        GeminiAiProvider gemini = mock(GeminiAiProvider.class);
        NvidiaAiProvider nvidia = mock(NvidiaAiProvider.class);
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("g-key"));
        when(gemini.getModels()).thenReturn(List.of("retired-model"));
        when(gemini.gerarMapaCompleto(eq(request), eq("g-key"), eq("retired-model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.GONE, "provider has retired this route"));
        when(nvidia.estaDisponivel()).thenReturn(true);
        when(nvidia.getApiKeys()).thenReturn(List.of("n-key"));
        when(nvidia.getModels()).thenReturn(List.of("n-model"));
        when(nvidia.gerarMapaCompleto(eq(request), eq("n-key"), eq("n-model"), any(Duration.class)))
                .thenReturn(new RespostaIaCompletaDTO(mapa, 12, 8, "n-model", "NVIDIA", null));

        RespostaIaCompletaDTO result = manager(gemini, nvidia, null, "gemini,nvidia").gerarMapaCompleto(request);

        assertEquals("NVIDIA", result.provedor());
        assertEquals("n-model", result.modelo());
        verify(nvidia).gerarMapaCompleto(eq(request), eq("n-key"), eq("n-model"), any(Duration.class));
    }

    @Test
    void rotatesKeysAfterEligibleFailure() {
        GeminiAiProvider gemini = mock(GeminiAiProvider.class);
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("key-one", "key-two"));
        when(gemini.getModels()).thenReturn(List.of("model"));
        when(gemini.gerarMapaCompleto(eq(request), eq("key-one"), eq("model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "invalid key"));
        when(gemini.gerarMapaCompleto(eq(request), eq("key-two"), eq("model"), any(Duration.class)))
                .thenReturn(new RespostaIaCompletaDTO(mapa, 4, 5, "model", "Google", null));

        RespostaIaCompletaDTO result = manager(gemini, null, null, "gemini").gerarMapaCompleto(request);
        assertEquals("Google", result.provedor());
        verify(gemini).gerarMapaCompleto(eq(request), eq("key-two"), eq("model"), any(Duration.class));
    }

    @Test
    void maxAttemptsPreservesKeyOrderAndStopsBeforeLaterProviders() {
        GeminiAiProvider gemini = mock(GeminiAiProvider.class);
        NvidiaAiProvider nvidia = mock(NvidiaAiProvider.class);
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("key-one", "key-two", "key-three"));
        when(gemini.getModels()).thenReturn(List.of("model"));
        when(gemini.gerarMapaCompleto(eq(request), eq("key-one"), eq("model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        when(gemini.gerarMapaCompleto(eq(request), eq("key-two"), eq("model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        when(nvidia.estaDisponivel()).thenReturn(true);
        when(nvidia.getApiKeys()).thenReturn(List.of("n-key"));
        when(nvidia.getModels()).thenReturn(List.of("n-model"));

        AiProviderManager manager = new AiProviderManager(gemini, nvidia, null, mock(MockAiProvider.class),
                false, "gemini,nvidia", 2, null);
        assertThrows(AiTemporarilyUnavailableException.class, () -> manager.gerarMapaCompleto(request));

        var ordered = inOrder(gemini);
        ordered.verify(gemini).gerarMapaCompleto(eq(request), eq("key-one"), eq("model"), any(Duration.class));
        ordered.verify(gemini).gerarMapaCompleto(eq(request), eq("key-two"), eq("model"), any(Duration.class));
        verify(gemini, never()).gerarMapaCompleto(eq(request), eq("key-three"), eq("model"), any(Duration.class));
        verify(nvidia, never()).gerarMapaCompleto(any(), any(), any(), any(Duration.class));
    }

    @Test
    void openRouterSendsModelsArrayAndUsesReturnedFallbackModel() {
        ObjectMapper mapper = new ObjectMapper();
        MapaIaPrompt promptSource = new MapaIaPrompt();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenRouterAiProvider provider = new OpenRouterAiProvider("secret", "first,second", "https://router.test/chat/completions",
                mapper, promptSource, builder.build());
        String payload = """
                {"choices":[{"message":{"content":"{\\"titulo\\":\\"Trilha\\",\\"ilhas\\":[{\\"tempId\\":\\"a\\",\\"titulo\\":\\"A\\"},{\\"tempId\\":\\"b\\",\\"titulo\\":\\"B\\"}]}"}}],"usage":{"prompt_tokens":11,"completion_tokens":22},"model":"second"}
                """;
        server.expect(requestTo("https://router.test/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer secret"))
                .andExpect(jsonPath("$.models[0]").value("first"))
                .andExpect(jsonPath("$.models[1]").value("second"))
                .andExpect(jsonPath("$.model").doesNotExist())
                .andExpect(jsonPath("$.response_format.type").value("json_object"))
                .andExpect(jsonPath("$.provider.require_parameters").doesNotExist())
                .andExpect(jsonPath("$.messages[0].content").exists())
                .andRespond(withSuccess(payload, MediaType.APPLICATION_JSON));

        RespostaIaCompletaDTO result = provider.gerarMapaCompleto(request, "secret", "first");
        assertEquals("second", result.modelo());
        assertEquals(11, result.tokensEntrada());
        assertEquals(22, result.tokensSaida());
        assertEquals("Trilha", result.mapa().titulo());
        server.verify();
    }

    @Test
    void request400DoesNotFallback() {
        GeminiAiProvider gemini = mock(GeminiAiProvider.class);
        NvidiaAiProvider nvidia = mock(NvidiaAiProvider.class);
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("key"));
        when(gemini.getModels()).thenReturn(List.of("model"));
        when(gemini.gerarMapaCompleto(eq(request), eq("key"), eq("model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "bad request"));
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> manager(gemini, nvidia, null, "gemini,nvidia").gerarMapaCompleto(request)).getStatusCode().value());
        verify(nvidia, never()).gerarMapaCompleto(any(), any(), any(), any(Duration.class));
    }

    @Test
    void invalidGeneratedMapFallsThroughToNextProvider() {
        GeminiAiProvider gemini = mock(GeminiAiProvider.class);
        NvidiaAiProvider nvidia = mock(NvidiaAiProvider.class);
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("g-key"));
        when(gemini.getModels()).thenReturn(List.of("g-model"));
        when(gemini.gerarMapaCompleto(eq(request), eq("g-key"), eq("g-model"), any(Duration.class)))
                .thenReturn(new RespostaIaCompletaDTO(new MapaIaResponseDTO("bad", null, null, List.of(), List.of()), 0, 0, "g-model", "Google", null));
        when(nvidia.estaDisponivel()).thenReturn(true);
        when(nvidia.getApiKeys()).thenReturn(List.of("n-key"));
        when(nvidia.getModels()).thenReturn(List.of("n-model"));
        when(nvidia.gerarMapaCompleto(eq(request), eq("n-key"), eq("n-model"), any(Duration.class)))
                .thenReturn(new RespostaIaCompletaDTO(mapa, 7, 8, "n-model", "NVIDIA", null));

        AiProviderManager manager = new AiProviderManager(gemini, nvidia, null, mock(MockAiProvider.class),
                false, "gemini,nvidia", 4, new AiResponseValidator(new ObjectMapper()));
        assertEquals("NVIDIA", manager.gerarMapaCompleto(request).provedor());
        verify(nvidia).gerarMapaCompleto(eq(request), eq("n-key"), eq("n-model"), any(Duration.class));
    }

    @Test
    void exhaustedProvidersReturnStable503Body() {
        GeminiAiProvider gemini = mock(GeminiAiProvider.class);
        NvidiaAiProvider nvidia = mock(NvidiaAiProvider.class);
        OpenRouterAiProvider openrouter = mock(OpenRouterAiProvider.class);
        when(gemini.estaDisponivel()).thenReturn(true);
        when(gemini.getApiKeys()).thenReturn(List.of("key"));
        when(gemini.getModels()).thenReturn(List.of("model"));
        when(gemini.gerarMapaCompleto(eq(request), eq("key"), eq("model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "private upstream details"));
        when(nvidia.estaDisponivel()).thenReturn(true);
        when(nvidia.getApiKeys()).thenReturn(List.of("n-key"));
        when(nvidia.getModels()).thenReturn(List.of("n-model"));
        when(nvidia.gerarMapaCompleto(eq(request), eq("n-key"), eq("n-model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "private upstream details"));
        when(openrouter.estaDisponivel()).thenReturn(true);
        when(openrouter.getApiKeys()).thenReturn(List.of("o-key"));
        when(openrouter.getModels()).thenReturn(List.of("o-model"));
        when(openrouter.gerarMapaCompleto(eq(request), eq("o-key"), eq("o-model"), any(Duration.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "private upstream details"));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> manager(gemini, nvidia, openrouter, "gemini,nvidia,openrouter").gerarMapaCompleto(request));
        var response = new ApiExceptionHandler().handleAiTemporarilyUnavailable(
                (AiTemporarilyUnavailableException) error);
        assertEquals(503, response.getStatusCode().value());
        assertEquals(Map.of("codigo", "AI_TEMPORARILY_UNAVAILABLE",
                "erro", "A geração de mapas está temporariamente indisponível. Nenhum mapa foi criado. Tente novamente em alguns minutos."), response.getBody());
        verify(nvidia).gerarMapaCompleto(eq(request), eq("n-key"), eq("n-model"), any(Duration.class));
        verify(openrouter).gerarMapaCompleto(eq(request), eq("o-key"), eq("o-model"), any(Duration.class));
    }

    @Test
    void noConfiguredProviderReturnsStructuredNotConfigured503() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> manager(null, null, null, "gemini,nvidia,openrouter").gerarMapaCompleto(request));
        var response = new ApiExceptionHandler().handleAiNotConfigured((AiNotConfiguredException) error);
        assertEquals(503, response.getStatusCode().value());
        assertEquals("AI_NOT_CONFIGURED", response.getBody().get("codigo"));
        assertEquals(AiNotConfiguredException.MESSAGE, response.getBody().get("erro"));
    }

    @Test
    void mockModeStillUsesOnlyMockProvider() {
        GeminiAiProvider gemini = mock(GeminiAiProvider.class);
        MockAiProvider mockProvider = new MockAiProvider(new ObjectMapper());
        AiProviderManager manager = new AiProviderManager(gemini, mockProvider, true);
        assertEquals("Mock", manager.gerarMapaCompleto(request).provedor());
        verifyNoInteractions(gemini);
    }

    private AiProviderManager manager(GeminiAiProvider gemini, NvidiaAiProvider nvidia,
                                      OpenRouterAiProvider openrouter, String order) {
        return new AiProviderManager(gemini, nvidia, openrouter, mock(MockAiProvider.class), false, order, 4, null);
    }
}
