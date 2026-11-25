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
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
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

@Component
public class GeminiAiProvider implements AiProvider {

    private static final Logger LOGGER = LoggerFactory.getLogger(GeminiAiProvider.class);

    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    @Autowired
    public GeminiAiProvider(
            @Value("${farol.ai.gemini.api-key:}") String apiKey,
            @Value("${farol.ai.gemini.model:gemini-3.8-flash}") String model,
            @Value("${farol.ai.gemini.timeout-seconds:35}") int timeoutSeconds,
            ObjectMapper objectMapper
    ) {
        this(apiKey, model, timeoutSeconds, objectMapper, null);
    }

    public GeminiAiProvider(
            String apiKey,
            String model,
            int timeoutSeconds,
            ObjectMapper objectMapper,
            RestClient restClient
    ) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model != null && !model.isBlank() ? model.trim() : "gemini-3.8-flash";
        this.timeoutSeconds = timeoutSeconds > 0 ? timeoutSeconds : 35;
        this.objectMapper = objectMapper;

        if (restClient != null) {
            this.restClient = restClient;
        } else {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofSeconds(5));
            factory.setReadTimeout(Duration.ofSeconds(this.timeoutSeconds));

            this.restClient = RestClient.builder()
                    .requestFactory(factory)
                    .build();
        }
    }

    @Override
    public String getNome() {
        return "GEMINI";
    }

    @Override
    public boolean estaDisponivel() {
        return apiKey != null && !apiKey.isBlank();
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

        try {
            return executarRequisicaoGemini(request, this.model);
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden erro) {
            LOGGER.error("Falha de autenticação/permissão na Google Gemini API (HTTP {}). Chave de API inválida ou sem permissão.", erro.getStatusCode());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Serviço de inteligência artificial indisponível por falha de configuração de acesso.");

        } catch (HttpClientErrorException.TooManyRequests erro) {
            LOGGER.warn("Cota ou rate limit da Google Gemini API excedido (HTTP 429).");
            Long retryAfter = extrairRetryAfterSegundos(erro.getResponseHeaders());
            throw new AiRateLimitException("A cota de inteligência artificial foi atingida temporariamente. Aguarde um minuto e tente novamente.", retryAfter);

        } catch (HttpClientErrorException.BadRequest erro) {
            LOGGER.error("Parâmetros inválidos enviados à Google Gemini API (HTTP 400). Detalhes: {}", sanitizarErro(erro.getResponseBodyAsString()));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível processar a solicitação com os parâmetros informados. Verifique os dados e tente novamente.");

        } catch (HttpClientErrorException.NotFound erro) {
            LOGGER.error("Modelo de IA '{}' não encontrado na Google Gemini API (HTTP 404). Detalhes: {}", model, sanitizarErro(erro.getResponseBodyAsString()));
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "O modelo de inteligência artificial configurado ('" + model + "') não foi encontrado no provedor Google.");

        } catch (HttpServerErrorException erro) {
            LOGGER.error("Google Gemini API retornou erro de servidor (HTTP {}). Detalhes: {}", erro.getStatusCode(), sanitizarErro(erro.getResponseBodyAsString()));
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "O serviço de inteligência artificial está temporariamente instável. Tente novamente em instantes.");

        } catch (ResourceAccessException erro) {
            LOGGER.error("Timeout ou falha de conectividade com a Google Gemini API após {}s.", timeoutSeconds);
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "O serviço de inteligência artificial demorou para responder. Tente novamente.");

        } catch (ResponseStatusException erro) {
            throw erro;

        } catch (Exception erro) {
            LOGGER.error("Falha ao processar resposta da Google Gemini API: {}", erro.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "A inteligência artificial retornou um formato inesperado: " + erro.getMessage());
        }
    }

    private RespostaIaCompletaDTO executarRequisicaoGemini(GerarMapaIaRequestDTO request, String modeloAlvo) throws Exception {
        String url = String.format(
                "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent",
                modeloAlvo
        );

        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.set("systemInstruction", criarSystemInstruction());

        ArrayNode contents = requestBody.putArray("contents");
        contents.add(criarUserContent(request));

        ObjectNode generationConfig = requestBody.putObject("generationConfig");
        generationConfig.put("responseMimeType", "application/json");
        generationConfig.put("temperature", 0.2);
        generationConfig.set("responseSchema", criarResponseSchema());

        LOGGER.info("Enviando requisição de geração de mapa para o modelo Gemini: {}", modeloAlvo);

        String responseJson = restClient.post()
                .uri(url)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody.toString())
                .retrieve()
                .body(String.class);

        MapaIaResponseDTO resultado = extrairEResolverJson(responseJson);

        int promptTokens = 0;
        int completionTokens = 0;
        try {
            JsonNode root = objectMapper.readTree(responseJson);
            JsonNode usage = root.path("usageMetadata");
            promptTokens = usage.path("promptTokenCount").asInt(0);
            completionTokens = usage.path("candidatesTokenCount").asInt(0);
        } catch (Exception ignored) {
        }

        if (promptTokens == 0 && completionTokens == 0) {
            promptTokens = Math.max(100, requestBody.toString().length() / 4);
            completionTokens = Math.max(200, responseJson != null ? responseJson.length() / 4 : 500);
        }

        LOGGER.info("Mapa gerado com sucesso pelo Gemini ({} ilhas, {} conexões, {} tokens entrada, {} tokens saída).",
                resultado.ilhas() != null ? resultado.ilhas().size() : 0,
                resultado.conexoes() != null ? resultado.conexoes().size() : 0,
                promptTokens, completionTokens);
        return new RespostaIaCompletaDTO(resultado, promptTokens, completionTokens, modeloAlvo, "Google", responseJson);
    }

    private String sanitizarErro(String raw) {
        if (raw == null || raw.isBlank()) {
            return "sem detalhes";
        }
        String sanitizado = raw.replaceAll("AIza[0-9A-Za-z\\-_]{35}", "[CHAVE_OCULTA]");
        return sanitizado.length() > 500 ? sanitizado.substring(0, 500) : sanitizado;
    }

    private ObjectNode criarSystemInstruction() {
        ObjectNode systemInstruction = objectMapper.createObjectNode();
        ArrayNode parts = systemInstruction.putArray("parts");
        parts.addObject().put("text", """
            Você é o motor pedagógico de inteligência artificial do Farol, uma plataforma acolhedora de orientação e planejamento de estudos.
            Sua missão é transformar os parâmetros de aprendizagem do usuário em uma trilha visual estruturada de 3 a 5 etapas (chamadas Ilhas), conectadas em um grafo direcionado progressivo, claro e motivador.
            
            DIRETRIZES MANDATÓRIAS DO DOMÍNIO FAROL:
            1. Crie entre 3 e 5 ilhas progressivas, numeradas com índice 'ordem' sequencial iniciando em 0.
            2. Cada ilha deve possuir:
               - "tempId": identificador temporário único ("ilha-1", "ilha-2", etc.).
               - "titulo": objetivo da etapa em até 100 caracteres.
               - "descricao": visão clara do aprendizado proporcionado.
               - "ordem": índice sequencial começando em 0.
               - "posicaoX" e "posicaoY": coordenadas visuais para o canvas. Use espaçamento horizontal de 330px entre ilhas consecutivas (ex: x=150, 480, 810... y=120).
               - "conteudo": objeto com "schemaVersion": 1 e "blocks" contendo blocos com "id", "type" ("heading", "paragraph", "list", "callout", "code", "reference") e "content": {"text": "..."}.
               - "topicos": lista de 2 a 4 tópicos essenciais com "titulo", "descricao" e "obrigatorio" (true ou false).
               - "tarefas": lista de 1 a 3 tarefas práticas com "titulo", "descricao", "obrigatoria" (true ou false) e "diasAposInicio" progressivo.
            3. Conexões: defina conexões direcionadas conectando a trilha logicamente do início ao fim (ex: ilha-1 -> ilha-2 -> ilha-3). Nunca conecte uma ilha a ela mesma.
            4. O idioma deve ser rigorosamente Português do Brasil.
            """);
        return systemInstruction;
    }

    private ObjectNode criarUserContent(GerarMapaIaRequestDTO request) {
        ObjectNode userContent = objectMapper.createObjectNode();
        userContent.put("role", "user");
        ArrayNode parts = userContent.putArray("parts");

        String promptUsuario = String.format("""
            Parâmetros do usuário para elaboração da rota de estudo:
            - Objetivo de aprendizagem: %s
            - Nível de conhecimento: %s
            - Conhecimentos prévios: %s
            - Disponibilidade semanal: %s horas por semana
            - Prazo estimado: %s semanas
            - Preferências e metodologia: %s
            """,
                sanitizar(request.getTitulo(), 180),
                sanitizar(request.getNivelConhecimento(), 50),
                sanitizar(request.getConhecimentosPrevios(), 1000),
                request.getDisponibilidadeSemanalHoras() != null ? request.getDisponibilidadeSemanalHoras() : 10,
                request.getPrazoSemanas() != null ? request.getPrazoSemanas() : 8,
                sanitizar(request.getPreferencias(), 1000)
        );

        parts.addObject().put("text", promptUsuario);
        return userContent;
    }

    private ObjectNode criarResponseSchema() {
        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "OBJECT");

        ObjectNode properties = schema.putObject("properties");
        properties.putObject("titulo").put("type", "STRING");
        properties.putObject("descricao").put("type", "STRING");
        properties.putObject("prazoDias").put("type", "INTEGER");

        // Ilhas array
        ObjectNode ilhasProperty = properties.putObject("ilhas");
        ilhasProperty.put("type", "ARRAY");
        ObjectNode ilhaItem = ilhasProperty.putObject("items");
        ilhaItem.put("type", "OBJECT");

        ObjectNode ilhaProps = ilhaItem.putObject("properties");
        ilhaProps.putObject("tempId").put("type", "STRING");
        ilhaProps.putObject("titulo").put("type", "STRING");
        ilhaProps.putObject("descricao").put("type", "STRING");
        ilhaProps.putObject("ordem").put("type", "INTEGER");
        ilhaProps.putObject("posicaoX").put("type", "NUMBER");
        ilhaProps.putObject("posicaoY").put("type", "NUMBER");

        // Conteudo
        ObjectNode conteudo = ilhaProps.putObject("conteudo");
        conteudo.put("type", "OBJECT");
        ObjectNode conteudoProps = conteudo.putObject("properties");
        conteudoProps.putObject("schemaVersion").put("type", "INTEGER");

        ObjectNode blocks = conteudoProps.putObject("blocks");
        blocks.put("type", "ARRAY");
        ObjectNode blockItem = blocks.putObject("items");
        blockItem.put("type", "OBJECT");
        ObjectNode blockProps = blockItem.putObject("properties");
        blockProps.putObject("id").put("type", "STRING");
        blockProps.putObject("type").put("type", "STRING");
        ObjectNode contentObj = blockProps.putObject("content");
        contentObj.put("type", "OBJECT");
        contentObj.putObject("properties").putObject("text").put("type", "STRING");
        ArrayNode blockReq = blockItem.putArray("required");
        blockReq.add("id").add("type").add("content");

        ArrayNode conteudoReq = conteudo.putArray("required");
        conteudoReq.add("schemaVersion").add("blocks");

        // Topicos
        ObjectNode topicos = ilhaProps.putObject("topicos");
        topicos.put("type", "ARRAY");
        ObjectNode topicoItem = topicos.putObject("items");
        topicoItem.put("type", "OBJECT");
        ObjectNode topicoProps = topicoItem.putObject("properties");
        topicoProps.putObject("titulo").put("type", "STRING");
        topicoProps.putObject("descricao").put("type", "STRING");
        topicoProps.putObject("obrigatorio").put("type", "BOOLEAN");
        ArrayNode topicoReq = topicoItem.putArray("required");
        topicoReq.add("titulo").add("obrigatorio");

        // Tarefas
        ObjectNode tarefas = ilhaProps.putObject("tarefas");
        tarefas.put("type", "ARRAY");
        ObjectNode tarefaItem = tarefas.putObject("items");
        tarefaItem.put("type", "OBJECT");
        ObjectNode tarefaProps = tarefaItem.putObject("properties");
        tarefaProps.putObject("titulo").put("type", "STRING");
        tarefaProps.putObject("descricao").put("type", "STRING");
        tarefaProps.putObject("obrigatoria").put("type", "BOOLEAN");
        tarefaProps.putObject("diasAposInicio").put("type", "INTEGER");
        ArrayNode tarefaReq = tarefaItem.putArray("required");
        tarefaReq.add("titulo").add("obrigatoria");

        ArrayNode ilhaReq = ilhaItem.putArray("required");
        ilhaReq.add("tempId").add("titulo").add("ordem").add("posicaoX").add("posicaoY").add("conteudo").add("topicos").add("tarefas");

        // Conexoes
        ObjectNode conexoesProperty = properties.putObject("conexoes");
        conexoesProperty.put("type", "ARRAY");
        ObjectNode conexaoItem = conexoesProperty.putObject("items");
        conexaoItem.put("type", "OBJECT");
        ObjectNode conexaoProps = conexaoItem.putObject("properties");
        conexaoProps.putObject("origemTempId").put("type", "STRING");
        conexaoProps.putObject("destinoTempId").put("type", "STRING");
        ArrayNode conexaoReq = conexaoItem.putArray("required");
        conexaoReq.add("origemTempId").add("destinoTempId");

        ArrayNode rootReq = schema.putArray("required");
        rootReq.add("titulo").add("descricao").add("ilhas").add("conexoes");

        return schema;
    }

    private String sanitizar(String texto, int maxChars) {
        if (texto == null) {
            return "";
        }
        // Remove caracteres de controle não imprimíveis, mantendo quebras de linha e tabs comuns
        String limpo = texto.replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "").trim();
        if (limpo.length() > maxChars) {
            limpo = limpo.substring(0, maxChars);
        }
        return limpo;
    }

    private MapaIaResponseDTO extrairEResolverJson(String responseJson) throws Exception {
        JsonNode rootNode = objectMapper.readTree(responseJson);

        if (rootNode.has("error")) {
            JsonNode errorNode = rootNode.path("error");
            String mensagemErro = errorNode.path("message").asText("Erro desconhecido retornado pela API");
            throw new IllegalStateException("Google Gemini API retornou erro: " + mensagemErro);
        }

        JsonNode candidates = rootNode.path("candidates");
        if (candidates.isMissingNode() || !candidates.isArray() || candidates.isEmpty()) {
            JsonNode promptFeedback = rootNode.path("promptFeedback");
            String blockReason = promptFeedback.path("blockReason").asText("");
            if (!blockReason.isBlank()) {
                throw new IllegalStateException("A solicitação foi bloqueada pelo filtro de segurança da IA: " + blockReason);
            }
            throw new IllegalStateException("A Google Gemini API não retornou candidatos de conteúdo válidos.");
        }

        JsonNode firstCandidate = candidates.get(0);
        String finishReason = firstCandidate.path("finishReason").asText("");
        JsonNode parts = firstCandidate.path("content").path("parts");

        if (parts.isMissingNode() || !parts.isArray() || parts.isEmpty()) {
            throw new IllegalStateException("O conteúdo gerado pela IA está vazio (finishReason: " + finishReason + ").");
        }

        String rawText = parts.get(0).path("text").asText("");
        if (rawText.isBlank()) {
            throw new IllegalStateException("O texto gerado pelo modelo está em branco.");
        }

        String jsonLimpo = limparMarkdownJson(rawText);
        return objectMapper.readValue(jsonLimpo, MapaIaResponseDTO.class);
    }

    private String limparMarkdownJson(String texto) {
        String limpo = texto.trim();
        if (limpo.startsWith("```json")) {
            limpo = limpo.substring(7);
        } else if (limpo.startsWith("```")) {
            limpo = limpo.substring(3);
        }

        if (limpo.endsWith("```")) {
            limpo = limpo.substring(0, limpo.length() - 3);
        }

        return limpo.trim();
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
