package com.farol.farol_backend.service.ai;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Set;

@Component
public class OpenRouterAiProvider extends OpenAiCompatibleAiProvider {
    private static final String ENDPOINT = "https://openrouter.ai/api/v1/chat/completions";
    private static final Set<String> MODELOS_COM_SCHEMA =
            Set.of("deepseek/deepseek-v4.1-flash-1017", "google/gemini-3.8-flash");

    @Autowired
    public OpenRouterAiProvider(
            @Value("${farol.ai.openrouter.api-keys:}") String keys,
            @Value("${farol.ai.openrouter.models:deepseek/deepseek-v4.1-flash-1017,google/gemini-3.8-flash}") String models,
            @Value("${farol.ai.openrouter.base-url:" + ENDPOINT + "}") String baseUrl,
            @Value("${farol.ai.openrouter.timeout-seconds:45}") int timeoutSeconds,
            ObjectMapper mapper, MapaIaPrompt prompt) {
        super("OPENROUTER", baseUrl, keys, models, true, mapper, prompt, timeoutSeconds, null);
    }

    public OpenRouterAiProvider(String keys, String models, String baseUrl, ObjectMapper mapper,
                                MapaIaPrompt prompt, RestClient client) {
        super("OPENROUTER", baseUrl, keys, models, true, mapper, prompt, 45, client);
    }

    @Override
    protected boolean configurarFormato(ObjectNode body, boolean gerarQuizzes, String model) {
        // O OpenRouter aplica o mesmo formato a toda a lista de modelos da requisição.
        if (!usaEndpoint(ENDPOINT) || !MODELOS_COM_SCHEMA.containsAll(getModels())) {
            return super.configurarFormato(body, gerarQuizzes, model);
        }
        enviarSchema(body, gerarQuizzes, true);
        body.putObject("provider").put("require_parameters", true);
        return true;
    }
}
