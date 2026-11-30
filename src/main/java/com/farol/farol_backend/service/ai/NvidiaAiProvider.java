package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Set;

@Component
public class NvidiaAiProvider extends OpenAiCompatibleAiProvider {
    private static final String ENDPOINT = "https://integrate.api.nvidia.com/v1/chat/completions";
    private static final String BOLT = "nvidia/nemotron-3.5-bolt-e4b";
    private static final Set<String> MODELOS_COM_SCHEMA =
            Set.of("nvidia/nemotron-3.5-super-vl-120b-a12b", BOLT, "stg/" + BOLT);

    @Autowired
    public NvidiaAiProvider(
            @Value("${farol.ai.nvidia.api-keys:}") String keys,
            @Value("${farol.ai.nvidia.models:nvidia/nemotron-3.5-super-vl-120b-a12b,nvidia/nemotron-3.5-bolt-e4b}") String models,
            @Value("${farol.ai.nvidia.base-url:" + ENDPOINT + "}") String baseUrl,
            @Value("${farol.ai.nvidia.timeout-seconds:25}") int timeoutSeconds,
            ObjectMapper mapper, MapaIaPrompt prompt) {
        super("NVIDIA", baseUrl, keys, models, false, mapper, prompt, timeoutSeconds, null);
    }

    public NvidiaAiProvider(String keys, String models, String baseUrl, ObjectMapper mapper,
                            MapaIaPrompt prompt, RestClient client) {
        super("NVIDIA", baseUrl, keys, models, false, mapper, prompt, 25, client);
    }

    @Override
    protected boolean configurarFormato(ObjectNode body, boolean gerarQuizzes, String model) {
        if (!usaEndpoint(ENDPOINT) || !MODELOS_COM_SCHEMA.contains(model)) {
            return super.configurarFormato(body, gerarQuizzes, model);
        }
        enviarSchema(body, gerarQuizzes, false);
        return true;
    }

    @Override
    protected void configurarRequisicao(ObjectNode body, GerarMapaIaRequestDTO request, String model) {
        if (request.isGerarQuizzes() && (BOLT.equals(model) || ("stg/" + BOLT).equals(model))) {
            // O limite padrão do Bolt é de 1.024 tokens. Quizzes precisam de espaço e tempo de saída.
            body.put("max_tokens", 4096);
            body.putObject("chat_template_kwargs").put("enable_thinking", false);
        }
    }
}
