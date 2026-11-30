package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;

@Component
public class GeminiAiProvider implements AiProvider {

    private static final Logger LOGGER = LoggerFactory.getLogger(GeminiAiProvider.class);

    private static final Set<String> MODELOS_COM_SCHEMA = Set.of("gemini-3.8-flash", "gemini-3.5-flash-lite");

    private final java.util.List<String> apiKeys;
    private final java.util.List<String> models;
    private final Duration timeout;
    private final ObjectMapper objectMapper;
    private final MapaIaPrompt prompt;
    private final AiHttpClient client;

    @Autowired
    public GeminiAiProvider(
            @Value("${farol.ai.gemini.api-keys:${farol.ai.gemini.api-key:}}") String apiKey,
            @Value("${farol.ai.gemini.models:${farol.ai.gemini.model:gemini-3.8-flash}}") String model,
            @Value("${farol.ai.gemini.timeout-seconds:35}") int timeoutSeconds,
            ObjectMapper objectMapper,
            MapaIaPrompt prompt
    ) {
        this(apiKey, model, timeoutSeconds, objectMapper, prompt, null);
    }

    public GeminiAiProvider(
            String apiKey,
            String model,
            int timeoutSeconds,
            ObjectMapper objectMapper,
            MapaIaPrompt prompt,
            RestClient restClient
    ) {
        this.apiKeys = splitConfig(apiKey);
        this.models = splitConfig(model).isEmpty() ? java.util.List.of("gemini-3.8-flash") : splitConfig(model);
        this.timeout = Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 35);
        this.objectMapper = objectMapper;
        this.prompt = prompt;
        this.client = new AiHttpClient("GEMINI", restClient);
    }

    @Override
    public String getNome() {
        return "GEMINI";
    }

    @Override
    public boolean estaDisponivel() {
        return !apiKeys.isEmpty();
    }

    public java.util.List<String> getApiKeys() { return apiKeys; }
    public java.util.List<String> getModels() { return models; }

    private static java.util.List<String> splitConfig(String value) {
        if (value == null || value.isBlank()) return java.util.List.of();
        return java.util.Arrays.stream(value.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).distinct().toList();
    }

    @Override
    public MapaIaResponseDTO gerarMapa(GerarMapaIaRequestDTO request) {
        return gerarMapaCompleto(request).mapa();
    }

    @Override
    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request) {
        if (!estaDisponivel()) {
            LOGGER.warn("Chave da Google Gemini API não está configurada no servidor.");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "O serviço de inteligência artificial não está habilitado no servidor.");
        }

        return gerarMapaCompleto(request, apiKeys.get(0), models.get(0));
    }

    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request, String chave, String modelo) {
        return gerarMapaCompleto(request, chave, modelo, timeout);
    }

    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request, String chave, String modelo, Duration limite) {
        try {
            Duration prazo = timeout.compareTo(limite) < 0 ? timeout : limite;
            return executarRequisicaoGemini(request, modelo, chave, prazo);
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden erro) {
            LOGGER.error("Falha de autenticação/permissão na Google Gemini API (HTTP {}). Chave de API inválida ou sem permissão.", erro.getStatusCode());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Serviço de inteligência artificial indisponível por falha de configuração de acesso.");

        } catch (HttpClientErrorException.TooManyRequests erro) {
            LOGGER.warn("Cota ou rate limit da Google Gemini API excedido (HTTP 429).");
            Long retryAfter = extrairRetryAfterSegundos(erro.getResponseHeaders());
            throw new AiRateLimitException("A cota de inteligência artificial foi atingida temporariamente. Aguarde um minuto e tente novamente.", retryAfter);

        } catch (HttpClientErrorException.BadRequest erro) {
            LOGGER.warn("Google Gemini rejeitou a solicitação (HTTP 400).");
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível processar a solicitação com os parâmetros informados. Verifique os dados e tente novamente.");

        } catch (HttpClientErrorException.NotFound erro) {
            LOGGER.warn("Modelo Gemini '{}' não foi encontrado (HTTP 404).", modelo);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "O modelo de inteligência artificial configurado não foi encontrado no provedor Google.");

        } catch (HttpServerErrorException erro) {
            LOGGER.warn("Google Gemini retornou falha de servidor (HTTP {}).", erro.getStatusCode());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "O serviço de inteligência artificial está temporariamente instável. Tente novamente em instantes.");

        } catch (ResponseStatusException erro) {
            throw erro;

        } catch (Exception erro) {
            LOGGER.warn("Resposta Gemini inválida ou inesperada.");
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "A inteligência artificial retornou um formato inesperado.");
        }
    }

    private RespostaIaCompletaDTO executarRequisicaoGemini(GerarMapaIaRequestDTO request, String modeloAlvo,
                                                           String chave, Duration prazo) throws Exception {
        String url = String.format(
                "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent",
                modeloAlvo
        );

        boolean gerarQuizzes = request.isGerarQuizzes();
        boolean suportaSchema = MODELOS_COM_SCHEMA.contains(modeloAlvo);
        String instrucao = prompt.systemInstruction();
        if (!suportaSchema) instrucao += MapaIaContrato.instrucaoFormato(gerarQuizzes);

        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.putObject("systemInstruction")
                .putArray("parts").addObject().put("text", instrucao);

        ArrayNode contents = requestBody.putArray("contents");
        ObjectNode userContent = contents.addObject();
        userContent.put("role", "user").putArray("parts").addObject().put("text", prompt.userContent(request));

        ObjectNode generationConfig = requestBody.putObject("generationConfig");
        generationConfig.put("temperature", 0.2);
        if (suportaSchema) {
            generationConfig.putObject("responseFormat").putObject("text")
                    .put("mimeType", "APPLICATION_JSON").set("schema", MapaIaContrato.schema(gerarQuizzes));
        } else {
            generationConfig.put("responseMimeType", "application/json");
        }

        LOGGER.info("Enviando requisição de geração de mapa para o modelo Gemini: {}", modeloAlvo);

        String responseJson = client.post(url, "x-goog-api-key", chave, requestBody.toString(), prazo);

        MapaIaResponseDTO resultado = extrairEResolverJson(responseJson, gerarQuizzes);

        int promptTokens = 0;
        int completionTokens = 0;
        try {
            JsonNode root = objectMapper.readTree(responseJson);
            JsonNode usage = root.path("usageMetadata");
            promptTokens = usage.path("promptTokenCount").asInt(0);
            completionTokens = usage.path("candidatesTokenCount").asInt(0);
        } catch (Exception ignored) {
        }

        LOGGER.info("Mapa gerado com sucesso pelo Gemini ({} ilhas, {} conexões, {} tokens entrada, {} tokens saída).",
                resultado.ilhas() != null ? resultado.ilhas().size() : 0,
                resultado.conexoes() != null ? resultado.conexoes().size() : 0,
                promptTokens, completionTokens);
        return new RespostaIaCompletaDTO(resultado, promptTokens, completionTokens, modeloAlvo, "Google", responseJson);
    }

    private MapaIaResponseDTO extrairEResolverJson(String responseJson, boolean gerarQuizzes) {
        JsonNode root = objectMapper.readTree(responseJson);
        JsonNode candidato = root.path("candidates").path(0);
        String motivo = candidato.path("finishReason").asText("");
        if (root.has("error") || (!motivo.isEmpty() && !"STOP".equals(motivo))) {
            throw new IllegalArgumentException("O Gemini n?o concluiu a resposta.");
        }
        StringBuilder texto = new StringBuilder();
        for (JsonNode parte : candidato.path("content").path("parts")) {
            if (!parte.path("thought").asBoolean(false) && parte.path("text").isTextual()) {
                texto.append(parte.path("text").asText());
            }
        }
        return MapaIaContrato.interpretar(objectMapper, texto.toString(), gerarQuizzes);
    }

    private Long extrairRetryAfterSegundos(HttpHeaders headers) {
        if (headers == null) {
            return null;
        }
        String valor = headers.getFirst(HttpHeaders.RETRY_AFTER);
        if (valor == null || valor.isBlank()) {
            return null;
        }
        valor = valor.trim();
        try {
            long segundos = Long.parseLong(valor);
            return segundos >= 0 ? segundos : null;
        } catch (NumberFormatException e) {
            try {
                ZonedDateTime data = ZonedDateTime.parse(valor, DateTimeFormatter.RFC_1123_DATE_TIME);
                long segundos = Duration.between(ZonedDateTime.now(ZoneOffset.UTC), data).toSeconds();
                return segundos >= 0 ? segundos : 0L;
            } catch (Exception ex) {
                LOGGER.debug("Cabeçalho Retry-After presente, mas não numérico ou data RFC_1123 válida.");
                return null;
            }
        }
    }
}
