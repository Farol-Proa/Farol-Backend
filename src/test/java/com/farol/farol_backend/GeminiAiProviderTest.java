package com.farol.farol_backend;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import com.farol.farol_backend.service.ai.AiRateLimitException;
import com.farol.farol_backend.service.ai.GeminiAiProvider;
import com.farol.farol_backend.service.ai.MapaIaPrompt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiAiProviderTest {

    private ObjectMapper objectMapper;
    private MockRestServiceServer mockServer;
    private GeminiAiProvider provider;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();

        provider = new GeminiAiProvider(
                "chave-teste-12345",
                "gemini-3.8-flash",
                30,
                objectMapper,
                new MapaIaPrompt(),
                restClient
        );
    }

    @Test
    void incluiSchemaDoQuizSomenteQuandoSolicitado() {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Java", null, null, null, null, null);
        String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent";
        String quizPath = "$.generationConfig.responseFormat.text.schema.properties.ilhas.items.properties.quiz";
        String resposta = """
                {"candidates":[{"content":{"parts":[{"text":"{\\"titulo\\":\\"Java\\",\\"ilhas\\":[]}"}]}}]}
                """;

        mockServer.expect(requestTo(url)).andExpect(jsonPath(quizPath).doesNotExist())
                .andRespond(withSuccess(resposta, MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo(url)).andExpect(jsonPath(quizPath + ".properties.perguntas").exists())
                .andRespond(withSuccess(resposta, MediaType.APPLICATION_JSON));

        assertEquals("Java", provider.gerarMapa(request).titulo());
        request.setGerarQuizzes(true);
        assertEquals("Java", provider.gerarMapa(request).titulo());
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve autenticar exclusivamente pelo cabeçalho x-goog-api-key e não na URL")
    void deveEnviarChavePorHeaderENaoNaUrl() {
        String respostaValida = """
        {
          "candidates": [
            {
              "content": {
                "parts": [
                  {
                    "text": "{\\"titulo\\":\\"Aprender Java\\",\\"descricao\\":\\"Trilha Java\\",\\"prazoDias\\":45,\\"ilhas\\":[],\\"conexoes\\":[]}"
                  }
                ]
              }
            }
          ]
        }
        """;

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "chave-teste-12345"))
                .andExpect(headerDoesNotExist("key"))
                .andExpect(jsonPath("$.systemInstruction").exists())
                .andExpect(jsonPath("$.generationConfig.responseFormat.text.mimeType").value("APPLICATION_JSON"))
                .andExpect(jsonPath("$.generationConfig.responseFormat.text.schema.properties.ilhas").exists())
                .andExpect(jsonPath("$.generationConfig.responseSchema").doesNotExist())
                .andExpect(jsonPath("$.systemInstruction.parts[0].text", not(containsString("JSON Schema"))))
                .andRespond(withSuccess(respostaValida, MediaType.APPLICATION_JSON));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Java", "Iniciante", "Nenhum", 10, 8, "Prática");
        MapaIaResponseDTO response = provider.gerarMapa(request);

        assertNotNull(response);
        assertEquals("Aprender Java", response.titulo());
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve sanitizar dados do usuário e remover caracteres de controle")
    void deveSanitizarDadosDoUsuario() {
        String respostaValida = """
        {
          "candidates": [
            {
              "content": {
                "parts": [
                  {
                    "text": "{\\"titulo\\":\\"Sanitizado\\",\\"descricao\\":\\"Ok\\",\\"prazoDias\\":30,\\"ilhas\\":[],\\"conexoes\\":[]}"
                  }
                ]
              }
            }
          ]
        }
        """;

        // Título com caractere de controle \u0000 e \u0007
        String tituloComControle = "Aprender\u0000 Java\u0007";

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andExpect(jsonPath("$.contents[0].parts[0].text", not(containsString("\u0000"))))
                .andExpect(jsonPath("$.contents[0].parts[0].text", not(containsString("\u0007"))))
                .andRespond(withSuccess(respostaValida, MediaType.APPLICATION_JSON));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO(tituloComControle, "Iniciante", null, 10, 8, null);
        MapaIaResponseDTO response = provider.gerarMapa(request);

        assertNotNull(response);
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve mapear HTTP 401 e 403 para BAD_GATEWAY com mensagem amigável sem expor a chave")
    void deveMapearErrosDeAutenticacao() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Objetivo", "Nível", null, 10, 8, null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> provider.gerarMapa(request));

        assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatusCode());
        assertFalse(ex.getReason().contains("chave-teste"));
        assertTrue(ex.getReason().contains("configuração"));
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve mapear HTTP 429 para TOO_MANY_REQUESTS com aviso de cota")
    void deveMapearErroDeCotaExcedida() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Objetivo", "Nível", null, 10, 8, null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> provider.gerarMapa(request));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        assertTrue(ex.getReason().contains("cota"));
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve extrair Retry-After em caso de HTTP 429 e lançar AiRateLimitException")
    void deveExtrairRetryAfterEmHttp429() {
        HttpHeaders headers = new HttpHeaders();
        headers.add("Retry-After", "3");

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).headers(headers));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Objetivo", "Nível", null, 10, 8, null);
        AiRateLimitException ex = assertThrows(AiRateLimitException.class, () -> provider.gerarMapa(request));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        assertEquals(3L, ex.getRetryAfterSeconds());
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve mapear HTTP 404 para BAD_GATEWAY informando modelo não encontrado e sem disparar fallbacks desativados")
    void deveMapearModeloNaoEncontradoHttp404ParaBadGatewaySemFallback() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND).body("{\"error\":{\"message\":\"models/gemini-3.8-flash is not found\"}}"));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Objetivo", "Nível", null, 10, 8, null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> provider.gerarMapa(request));

        assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatusCode());
        assertTrue(ex.getReason().contains("não foi encontrado no provedor Google"));
        assertFalse(ex.getReason().contains("models/gemini-3.8-flash"));
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve extrair tokens de entrada e saída corretamente do usageMetadata")
    void deveExtrairTokensDeEntradaESaida() {
        String respostaComUso = """
        {
          "candidates": [
            {
              "content": {
                "parts": [
                  {
                    "text": "{\\"titulo\\":\\"Aprender Java\\",\\"descricao\\":\\"Trilha Java\\",\\"prazoDias\\":45,\\"ilhas\\":[],\\"conexoes\\":[]}"
                  }
                ]
              }
            }
          ],
          "usageMetadata": {
            "promptTokenCount": 350,
            "candidatesTokenCount": 820,
            "totalTokenCount": 1170
          }
        }
        """;

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withSuccess(respostaComUso, MediaType.APPLICATION_JSON));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Java", "Iniciante", null, 10, 8, null);
        RespostaIaCompletaDTO respostaCompleta = provider.gerarMapaCompleto(request);

        assertNotNull(respostaCompleta);
        assertEquals(350, respostaCompleta.tokensEntrada());
        assertEquals(820, respostaCompleta.tokensSaida());
        assertEquals("gemini-3.8-flash", respostaCompleta.modelo());
        assertEquals("Google", respostaCompleta.provedor());
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve mapear HTTP 503 para BAD_GATEWAY com aviso de indisponibilidade")
    void deveMapearErroDeIndisponibilidade() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Objetivo", "Nível", null, 10, 8, null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> provider.gerarMapa(request));

        assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatusCode());
        assertTrue(ex.getReason().contains("instável"));
        mockServer.verify();
    }

    @Test
    @DisplayName("Deve mapear resposta vazia ou malformada para BAD_GATEWAY")
    void deveMapearRespostaMalformada() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withSuccess("{\"candidates\":[]}", MediaType.APPLICATION_JSON));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Objetivo", "Nível", null, 10, 8, null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> provider.gerarMapa(request));

        assertEquals(HttpStatus.BAD_GATEWAY, ex.getStatusCode());
        assertTrue(ex.getReason().contains("formato inesperado"));
        mockServer.verify();
    }

    @Test
    void rejeitaRespostaTruncadaMesmoQuandoOTextoFormaJson() {
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent"))
                .andRespond(withSuccess("""
                        {"candidates":[{"finishReason":"MAX_TOKENS","content":{"parts":[{"text":"{\\"titulo\\":\\"Mapa\\",\\"ilhas\\":[]}"}]}}]}
                        """, MediaType.APPLICATION_JSON));

        var pedido = new GerarMapaIaRequestDTO("Java", null, null, null, null, null);
        var erro = assertThrows(ResponseStatusException.class, () -> provider.gerarMapa(pedido));
        assertEquals(HttpStatus.BAD_GATEWAY, erro.getStatusCode());
        mockServer.verify();
    }

    @Test
    void usaModoJsonComContratoNoPromptParaOutroModeloConfigurado() {
        String modelo = "gemini-customizado";
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/" + modelo + ":generateContent"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.responseFormat").doesNotExist())
                .andExpect(jsonPath("$.systemInstruction.parts[0].text", containsString("JSON Schema")))
                .andRespond(withSuccess("""
                        {"candidates":[{"finishReason":"STOP","content":{"parts":[
                            {"thought":true,"text":"raciocínio"},
                            {"text":"{\\"titulo\\":\\"Mapa\\","},
                            {"text":"\\"ilhas\\":[]}"}
                        ]}}]}
                        """, MediaType.APPLICATION_JSON));

        var pedido = new GerarMapaIaRequestDTO("Java", null, null, null, null, null);
        assertEquals("Mapa", provider.gerarMapaCompleto(pedido, "chave-teste", modelo).mapa().titulo());
        mockServer.verify();
    }
}
