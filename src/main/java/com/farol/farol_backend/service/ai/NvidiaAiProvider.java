package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Component
public class NvidiaAiProvider extends OpenAiCompatibleAiProvider {
    @Autowired
    public NvidiaAiProvider(
            @Value("${farol.ai.nvidia.api-keys:}") String keys,
            @Value("${farol.ai.nvidia.models:nvidia/nemotron-3.5-super-vl-120b-a12b,nvidia/nemotron-3.5-bolt-e4b}") String models,
            @Value("${farol.ai.nvidia.base-url:https://integrate.api.nvidia.com/v1/chat/completions}") String baseUrl,
            @Value("${farol.ai.nvidia.timeout-seconds:25}") int timeoutSeconds,
            ObjectMapper mapper, MapaIaPrompt prompt) {
        super("NVIDIA", baseUrl, keys, models, false, mapper, prompt, timeoutSeconds, null);
    }

    public NvidiaAiProvider(String keys, String models, String baseUrl, ObjectMapper mapper,
                            MapaIaPrompt prompt, RestClient client) {
        super("NVIDIA", baseUrl, keys, models, false, mapper, prompt, 25, client);
    }

    @Override
    protected void configurarRequisicao(ObjectNode body, GerarMapaIaRequestDTO request, String model) {
        if (request.isGerarQuizzes() && "nvidia/nemotron-3.5-bolt-e4b".equals(model)) {
            // O limite padrão do Bolt é de 1.024 tokens. Quizzes precisam de espaço e tempo de saída.
            body.put("max_tokens", 4096);
            body.putObject("chat_template_kwargs").put("enable_thinking", false);
        }
    }
}
