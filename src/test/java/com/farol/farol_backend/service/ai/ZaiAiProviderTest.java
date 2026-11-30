package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ZaiAiProviderTest {
    private static final String ENDPOINT = "https://api.z.ai/api/paas/v4/chat/completions";
    private static final String PRINCIPAL = "glm-4.7-flash";
    private static final String RESERVA = "glm-4.5-flash";

    private final ObjectMapper mapper = new ObjectMapper();
    private final GerarMapaIaRequestDTO pedido = new GerarMapaIaRequestDTO("Aprender Java", null, null, null, null, null);
    private MockRestServiceServer servidor;
    private ZaiAiProvider zai;

    @BeforeEach
    void prepararProvedor() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        MapaIaPrompt prompt = new MapaIaPrompt();
        zai = new ZaiAiProvider("chave-de-teste", PRINCIPAL + "," + RESERVA, ENDPOINT, 35,
                mapper, prompt, builder.build());
    }

    @Test
    void enviaOMesmoPromptDoFarolComAutenticacaoEModoJson() {
        pedido.setGerarQuizzes(true);
        servidor.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer chave-de-teste"))
                .andExpect(jsonPath("$.model").value(PRINCIPAL))
                .andExpect(jsonPath("$.models").doesNotExist())
                .andExpect(jsonPath("$.stream").value(false))
                .andExpect(jsonPath("$.response_format.type").value("json_object"))
                .andExpect(jsonPath("$.response_format.json_schema").doesNotExist())
                .andExpect(jsonPath("$.max_tokens").value(4096))
                .andExpect(jsonPath("$.thinking.type").value("disabled"))
                .andExpect(jsonPath("$.messages[0].content", containsString(MapaIaContrato.schema(true).toString())))
                .andExpect(jsonPath("$.messages[1].content", containsString("Generate quizzes: yes")))
                .andRespond(withSuccess(resposta(PRINCIPAL), MediaType.APPLICATION_JSON));

        var resultado = manager().gerarMapaCompleto(pedido);

        assertEquals("Z.ai", resultado.provedor());
        assertEquals(PRINCIPAL, resultado.modelo());
        assertEquals("Trilha", resultado.mapa().titulo());
        assertEquals(12, resultado.tokensEntrada());
        assertEquals(84, resultado.tokensSaida());
        servidor.verify();
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"BAD_REQUEST", "TOO_MANY_REQUESTS"})
    void tentaOutroFlashQuandoPrimeiroModeloNaoExisteOuAtingeLimite(HttpStatus status) {
        String codigo = status == HttpStatus.BAD_REQUEST ? "1211" : "1302";
        servidor.expect(requestTo(ENDPOINT))
                .andExpect(jsonPath("$.model").value(PRINCIPAL))
                .andRespond(withStatus(status).header(HttpHeaders.RETRY_AFTER, "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":\"" + codigo + "\"}}"));
        servidor.expect(requestTo(ENDPOINT))
                .andExpect(jsonPath("$.model").value(RESERVA))
                .andExpect(jsonPath("$.thinking").doesNotExist())
                .andRespond(withSuccess(resposta(RESERVA), MediaType.APPLICATION_JSON));

        assertEquals(RESERVA, manager().gerarMapaCompleto(pedido).modelo());
        servidor.verify();
    }

    @Test
    void conservaErroDeEntradaSemExporMensagemDoProvedor() {
        servidor.expect(requestTo(ENDPOINT))
                .andExpect(jsonPath("$.model").value(PRINCIPAL))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"error":{"code":"1261","message":"detalhes do texto recebido"}}
                                """));

        var erro = assertThrows(ResponseStatusException.class, () -> manager().gerarMapaCompleto(pedido));

        assertEquals(HttpStatus.BAD_REQUEST, erro.getStatusCode());
        assertFalse(erro.getMessage().contains("detalhes do texto recebido"));
        servidor.verify();
    }

    private AiProviderManager manager() {
        return new AiProviderManager(null, null, zai, null, null, false,
                "zai", 2, 100, new AiResponseValidator(mapper));
    }

    private String resposta(String modelo) {
        return mapper.writeValueAsString(Map.of(
                "model", modelo,
                "choices", List.of(Map.of("finish_reason", "stop", "message", Map.of("content", """
                        {"titulo":"Trilha","ilhas":[{"tempId":"a","titulo":"Tipos"},{"tempId":"b","titulo":"Prática"}]}
                        """))),
                "usage", Map.of("prompt_tokens", 12, "completion_tokens", 84)));
    }
}
