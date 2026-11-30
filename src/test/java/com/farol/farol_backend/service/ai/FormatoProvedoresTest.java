package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FormatoProvedoresTest {
    private static final String NVIDIA = "https://integrate.api.nvidia.com/v1/chat/completions";
    private static final String OPENROUTER = "https://openrouter.ai/api/v1/chat/completions";
    private static final String DEEPSEEK = "deepseek/deepseek-v4.1-flash-1017";
    private static final String GEMINI = "google/gemini-3.8-flash";
    private static final String MAPA = """
            {"titulo":"Java","ilhas":[{"tempId":"a","titulo":"Tipos"},{"tempId":"b","titulo":"Prática"}]}
            """;

    private final ObjectMapper mapper = new ObjectMapper();
    private final MapaIaPrompt prompt = new MapaIaPrompt();
    private final GerarMapaIaRequestDTO pedido = new GerarMapaIaRequestDTO("Java", null, null, null, null, null);

    @ParameterizedTest
    @ValueSource(strings = {"nvidia/nemotron-3.5-super-vl-120b-a12b", "nvidia/nemotron-3.5-bolt-e4b",
            "stg/nvidia/nemotron-3.5-bolt-e4b"})
    void nvidiaEnviaSchemaAosModelosDocumentados(String modelo) {
        RestClient.Builder http = RestClient.builder();
        var servidor = MockRestServiceServer.bindTo(http).build();
        var nvidia = new NvidiaAiProvider("chave-teste", modelo, NVIDIA, mapper, prompt, http.build());

        servidor.expect(requestTo(NVIDIA))
                .andExpect(jsonPath("$.model").value(modelo))
                .andExpect(jsonPath("$.response_format.type").value("json_schema"))
                .andExpect(jsonPath("$.response_format.json_schema.name").value("farol_mapa"))
                .andExpect(jsonPath("$.response_format.json_schema.schema.properties.ilhas.items.properties.quiz").doesNotExist())
                .andExpect(jsonPath("$.messages[0].content", not(containsString("JSON Schema"))))
                .andRespond(withSuccess(resposta(modelo, "stop", MAPA), MediaType.APPLICATION_JSON));

        assertEquals("Java", nvidia.gerarMapa(pedido).titulo());
        servidor.verify();
    }

    @Test
    void nvidiaUsaModoJsonQuandoOModeloNaoTemCapacidadeConfirmada() {
        RestClient.Builder http = RestClient.builder();
        var servidor = MockRestServiceServer.bindTo(http).build();
        var nvidia = new NvidiaAiProvider("chave-teste", "modelo-desconhecido", NVIDIA, mapper, prompt, http.build());
        servidor.expect(requestTo(NVIDIA))
                .andExpect(jsonPath("$.response_format.type").value("json_object"))
                .andExpect(jsonPath("$.response_format.json_schema").doesNotExist())
                .andExpect(jsonPath("$.messages[0].content", containsString(MapaIaContrato.schema(false).toString())))
                .andRespond(withSuccess(resposta("modelo-desconhecido", "stop", MAPA), MediaType.APPLICATION_JSON));

        assertEquals("Java", nvidia.gerarMapa(pedido).titulo());
        servidor.verify();
    }

    @Test
    void openRouterExigeRotaCompativelEPermiteQuizNulo() {
        RestClient.Builder http = RestClient.builder();
        var servidor = MockRestServiceServer.bindTo(http).build();
        var openRouter = new OpenRouterAiProvider("chave-teste", DEEPSEEK + "," + GEMINI,
                OPENROUTER, mapper, prompt, http.build());
        pedido.setGerarQuizzes(true);
        String quizPath = "$.response_format.json_schema.schema.properties.ilhas.items.properties.quiz";
        servidor.expect(requestTo(OPENROUTER))
                .andExpect(jsonPath("$.models[0]").value(DEEPSEEK))
                .andExpect(jsonPath("$.models[1]").value(GEMINI))
                .andExpect(jsonPath("$.provider.require_parameters").value(true))
                .andExpect(jsonPath("$.response_format.type").value("json_schema"))
                .andExpect(jsonPath("$.response_format.json_schema.strict").value(true))
                .andExpect(jsonPath(quizPath + ".type[1]").value("null"))
                .andRespond(withSuccess(resposta(GEMINI, "stop",
                        MAPA.replace("\"titulo\":\"Tipos\"", "\"titulo\":\"Tipos\",\"quiz\":null")), MediaType.APPLICATION_JSON));
        assertEquals(GEMINI, openRouter.gerarMapaCompleto(pedido).modelo());
        servidor.verify();
    }

    @Test
    void trocaDeProvedorQuandoRotaEstritaNaoExisteOuRespostaFalha() {
        RestClient.Builder http = RestClient.builder();
        var servidor = MockRestServiceServer.bindTo(http).build();
        RestClient cliente = http.build();
        var openRouter = new OpenRouterAiProvider("chave-teste", DEEPSEEK, OPENROUTER, mapper, prompt, cliente);
        var nvidia = new NvidiaAiProvider("chave-teste", "modelo-incorreto,modelo-correto", NVIDIA, mapper, prompt, cliente);
        var manager = new AiProviderManager(null, nvidia, openRouter, null, false,
                "openrouter,nvidia", 3, new AiResponseValidator(mapper));
        servidor.expect(requestTo(OPENROUTER)).andRespond(withResourceNotFound());
        servidor.expect(requestTo(NVIDIA)).andExpect(jsonPath("$.model").value("modelo-incorreto"))
                .andRespond(withSuccess(resposta("modelo-incorreto", "stop", MAPA.replace("\"Java\"", "true")),
                        MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(NVIDIA)).andExpect(jsonPath("$.model").value("modelo-correto"))
                .andRespond(withSuccess(resposta("modelo-correto", "stop", MAPA), MediaType.APPLICATION_JSON));

        assertEquals("modelo-correto", manager.gerarMapaCompleto(pedido).modelo());
        servidor.verify();
    }

    private String resposta(String modelo, String termino, String conteudo) {
        return mapper.writeValueAsString(Map.of("model", modelo,
                "choices", List.of(Map.of("finish_reason", termino, "message", Map.of("content", conteudo)))));
    }
}
