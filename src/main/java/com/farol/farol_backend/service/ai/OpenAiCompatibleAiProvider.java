package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.List;

/** Formato de chat completions compartilhado pelos provedores compatíveis. */
public abstract class OpenAiCompatibleAiProvider implements AiProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(OpenAiCompatibleAiProvider.class);
    private final String name;
    private final String baseUrl;
    private final List<String> apiKeys;
    private final List<String> models;
    private final boolean sendModelsArray;
    private final ObjectMapper mapper;
    private final MapaIaPrompt prompt;
    private final Duration timeout;
    private final AiHttpClient client;

    protected OpenAiCompatibleAiProvider(String name, String baseUrl, String keys, String models,
                                        boolean sendModelsArray, ObjectMapper mapper,
                                        MapaIaPrompt prompt, int timeoutSeconds, RestClient client) {
        this.name = name;
        this.baseUrl = trimBaseUrl(baseUrl);
        this.apiKeys = split(keys);
        this.models = split(models);
        this.sendModelsArray = sendModelsArray;
        this.mapper = mapper;
        this.prompt = prompt;
        this.timeout = Duration.ofSeconds(Math.max(1, timeoutSeconds));
        this.client = new AiHttpClient(name, client);
    }

    @Override public String getNome() { return name; }
    @Override public boolean estaDisponivel() { return !apiKeys.isEmpty() && !models.isEmpty(); }
    public List<String> getApiKeys() { return apiKeys; }
    public List<String> getModels() { return models; }
    public boolean usesModelsArrayFallback() { return sendModelsArray; }

    @Override
    public MapaIaResponseDTO gerarMapa(GerarMapaIaRequestDTO request) {
        return gerarMapaCompleto(request).mapa();
    }

    @Override
    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request) {
        return gerarMapaCompleto(request, apiKeys.get(0), models.get(0));
    }

    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request, String key, String model) {
        return gerarMapaCompleto(request, key, model, timeout);
    }

    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request, String key, String model, Duration limite) {
        ObjectNode body = mapper.createObjectNode();
        if (sendModelsArray) {
            ArrayNode modelChoices = body.putArray("models");
            models.forEach(modelChoices::add);
        } else {
            body.put("model", model);
        }
        body.put("temperature", 0.2);
        body.put("stream", false);
        boolean schemaEnviado = configurarFormato(body, request.isGerarQuizzes(), model);
        String instrucao = prompt.systemInstruction();
        if (!schemaEnviado) instrucao += MapaIaContrato.instrucaoFormato(request.isGerarQuizzes());
        configurarRequisicao(body, request, model);
        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content", instrucao);
        messages.addObject().put("role", "user").put("content", prompt.userContent(request));

        try {
            Duration prazo = timeout.compareTo(limite) < 0 ? timeout : limite;
            String raw = client.post(baseUrl, HttpHeaders.AUTHORIZATION, "Bearer " + key, body.toString(), prazo);
            JsonNode root = mapper.readTree(raw);
            JsonNode choice = root.path("choices").path(0);
            JsonNode mensagem = choice.path("message");
            String motivo = choice.path("finish_reason").asText("");
            if (root.has("error") || (!motivo.isEmpty() && !motivo.equals("stop"))
                    || mensagem.hasNonNull("refusal")) {
                LOGGER.warn("{} não concluiu a resposta do mapa.", name);
                throw respostaInvalida();
            }
            JsonNode content = mensagem.path("content");
            if (!content.isTextual() || content.asText().isBlank()) {
                throw respostaInvalida();
            }
            MapaIaResponseDTO mapa = MapaIaContrato.interpretar(mapper, content.asText(), request.isGerarQuizzes());
            int input = root.path("usage").path("prompt_tokens").asInt(0);
            int output = root.path("usage").path("completion_tokens").asInt(0);
            String actualModel = root.path("model").asText(model);
            String vendor = name.equals("OPENROUTER") ? "OpenRouter" : name;
            return new RespostaIaCompletaDTO(mapa, input, output, actualModel, vendor, raw);
        } catch (HttpClientErrorException.BadRequest e) {
            throw new ResponseStatusException(statusDeRequisicaoRejeitada(e), "O provedor rejeitou a solicitação de geração.");
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 429) {
                Long retryAfter = null;
                String value = e.getResponseHeaders() == null ? null : e.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER);
                if (value != null) retryAfter = parseRetryAfter(value);
                throw new AiRateLimitException("Limite temporário do provedor de IA.", retryAfter);
            }
            // Do not propagate upstream bodies; the manager uses status for safe fallback decisions.
            throw new ResponseStatusException(e.getStatusCode(), "Falha no provedor de inteligência artificial.");
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            LOGGER.warn("{} retornou um JSON de mapa inválido.", name);
            throw respostaInvalida();
        }
    }

    protected void configurarRequisicao(ObjectNode body, GerarMapaIaRequestDTO request, String model) {}

    protected boolean configurarFormato(ObjectNode body, boolean gerarQuizzes, String model) {
        body.putObject("response_format").put("type", "json_object");
        return false;
    }

    protected boolean usaEndpoint(String endpoint) {
        return baseUrl.equals(endpoint);
    }

    protected void enviarSchema(ObjectNode body, boolean gerarQuizzes, boolean estrito) {
        ObjectNode formato = body.putObject("response_format").put("type", "json_schema")
                .putObject("json_schema").put("name", MapaIaContrato.NOME_SCHEMA);
        if (estrito) formato.put("strict", true);
        formato.set("schema", estrito ? MapaIaContrato.schemaEstrito(gerarQuizzes) : MapaIaContrato.schema(gerarQuizzes));
    }

    protected HttpStatus statusDeRequisicaoRejeitada(HttpClientErrorException.BadRequest erro) {
        return HttpStatus.BAD_REQUEST;
    }

    private ResponseStatusException respostaInvalida() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "A inteligência artificial retornou uma resposta inválida.");
    }

    private static List<String> split(String value) {
        if (value == null || value.isBlank()) return List.of();
        return java.util.Arrays.stream(value.split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).distinct().toList();
    }

    private static String trimBaseUrl(String value) {
        if (value == null || value.isBlank()) return "";
        String result = value.trim();
        return result.endsWith("/") ? result.substring(0, result.length() - 1) : result;
    }

    private static Long parseRetryAfter(String value) {
        try { return Math.max(0, Long.parseLong(value.trim())); }
        catch (NumberFormatException ignored) {
            try {
                java.time.ZonedDateTime retryAt = java.time.ZonedDateTime.parse(value.trim(),
                        java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME);
                return Math.max(0, java.time.Duration.between(java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC), retryAt).toSeconds());
            } catch (RuntimeException invalidHeader) { return null; }
        }
    }
}
