package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Component
public class ZaiAiProvider extends OpenAiCompatibleAiProvider {
    private static final String GLM_47_FLASH = "glm-4.7-flash";
    private static final String MODELOS_PADRAO = GLM_47_FLASH + ",glm-4.5-flash";
    private static final String ENDPOINT_PADRAO = "https://api.z.ai/api/paas/v4/chat/completions";
    private static final int TIMEOUT_PADRAO = 35;

    private final ObjectMapper mapper;

    @Autowired
    public ZaiAiProvider(
            @Value("${farol.ai.zai.api-keys:}") String keys,
            @Value("${farol.ai.zai.models:" + MODELOS_PADRAO + "}") String models,
            @Value("${farol.ai.zai.base-url:" + ENDPOINT_PADRAO + "}") String baseUrl,
            @Value("${farol.ai.zai.timeout-seconds:" + TIMEOUT_PADRAO + "}") int timeoutSeconds,
            ObjectMapper mapper, MapaIaPrompt prompt) {
        this(keys, models, baseUrl, timeoutSeconds, mapper, prompt, null);
    }

    ZaiAiProvider(String keys, String models, String baseUrl, int timeoutSeconds,
                  ObjectMapper mapper, MapaIaPrompt prompt, RestClient client) {
        super("Z.ai", baseUrl, keys, models, false, mapper, prompt, timeoutSeconds, client);
        this.mapper = mapper;
    }

    @Override
    protected void configurarRequisicao(ObjectNode body, GerarMapaIaRequestDTO request, String model) {
        body.put("max_tokens", 4096);
        if (GLM_47_FLASH.equalsIgnoreCase(model)) {
            // Deixa o tempo de geração para a resposta em JSON.
            body.putObject("thinking").put("type", "disabled");
        }
    }

    @Override
    protected HttpStatus statusDeRequisicaoRejeitada(HttpClientErrorException.BadRequest erro) {
        try {
            int codigo = mapper.readTree(erro.getResponseBodyAsString()).path("error").path("code").asInt(-1);
            // A Z.ai usa HTTP 400 também para modelos ou endpoints indisponíveis.
            return switch (codigo) {
                case 1211, 1222 -> HttpStatus.NOT_FOUND;
                case 1212 -> HttpStatus.BAD_GATEWAY;
                case 1221 -> HttpStatus.GONE;
                default -> HttpStatus.BAD_REQUEST;
            };
        } catch (JacksonException respostaNaoPadronizada) {
            return HttpStatus.BAD_REQUEST;
        }
    }
}
