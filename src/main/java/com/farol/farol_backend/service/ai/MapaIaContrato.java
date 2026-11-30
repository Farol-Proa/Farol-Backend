package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;

final class MapaIaContrato {
    static final String NOME_SCHEMA = "farol_mapa";
    private static final String RECURSO = "/ai/mapa-gerado.schema.json";
    private static final ObjectNode SCHEMA = carregarSchema();

    private MapaIaContrato() {}

    static ObjectNode schema(boolean gerarQuizzes) {
        ObjectNode copia = SCHEMA.deepCopy();
        if (!gerarQuizzes) propriedadesIlha(copia).remove("quiz");
        return copia;
    }

    static ObjectNode schemaEstrito(boolean gerarQuizzes) {
        ObjectNode copia = schema(gerarQuizzes);
        tornarCamposObrigatorios(copia);
        return copia;
    }

    static String instrucaoFormato(boolean gerarQuizzes) {
        return "\nReturn one JSON object without Markdown. Follow this JSON Schema:\n" + schema(gerarQuizzes);
    }

    static MapaIaResponseDTO interpretar(ObjectMapper mapper, String texto, boolean gerarQuizzes) {
        JsonNode resposta = mapper.reader()
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .with(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .readTree(limparCercaMarkdown(texto));
        ObjectNode contrato = schema(gerarQuizzes);
        JsonNode contratoQuiz = propriedadesIlha(contrato).path("quiz");

        // Uma ilha válida continua utilizável quando apenas o quiz opcional é inválido.
        for (JsonNode ilha : resposta.path("ilhas")) {
            if (ilha instanceof ObjectNode objeto && objeto.has("quiz")) {
                JsonNode quiz = objeto.get("quiz");
                if (!gerarQuizzes || quiz.isNull() || !corresponde(quiz, contratoQuiz)) objeto.remove("quiz");
            }
        }

        if (!corresponde(resposta, contrato) || resposta.path("titulo").asText().isBlank()) {
            throw new IllegalArgumentException("A resposta não atende ao contrato do mapa.");
        }
        for (JsonNode ilha : resposta.path("ilhas")) {
            if (ilha.path("titulo").asText().isBlank() || ilha.path("tempId").asText().isBlank()) {
                throw new IllegalArgumentException("A ilha precisa de título e identificador.");
            }
        }
        return mapper.treeToValue(resposta, MapaIaResponseDTO.class);
    }

    private static ObjectNode carregarSchema() {
        try (InputStream stream = MapaIaContrato.class.getResourceAsStream(RECURSO)) {
            if (stream == null) throw new IllegalStateException("Contrato de IA ausente: " + RECURSO);
            return (ObjectNode) new ObjectMapper().readTree(stream);
        } catch (IOException erro) {
            throw new IllegalStateException("Falha ao carregar o contrato de IA.", erro);
        }
    }

    private static ObjectNode propriedadesIlha(ObjectNode contrato) {
        return (ObjectNode) contrato.path("properties").path("ilhas").path("items").path("properties");
    }

    // Endpoints estritos exigem todas as propriedades em required. null representa um campo opcional.
    private static void tornarCamposObrigatorios(ObjectNode schema) {
        if (schema.path("properties") instanceof ObjectNode propriedades) {
            ArrayNode originais = (ArrayNode) schema.get("required");
            ArrayNode obrigatorios = schema.putArray("required");
            propriedades.properties().forEach(campo -> {
                String nome = campo.getKey();
                ObjectNode tipo = (ObjectNode) campo.getValue();
                tornarCamposObrigatorios(tipo);
                if (!contem(originais, nome)) {
                    String nomeTipo = tipo.path("type").asText();
                    tipo.putArray("type").add(nomeTipo).add("null");
                }
                obrigatorios.add(nome);
            });
        } else if (schema.path("items") instanceof ObjectNode itens) {
            tornarCamposObrigatorios(itens);
        }
    }

    // Subconjunto usado neste contrato: objetos fechados, arrays, tipos simples e enum.
    // As regras de negócio são verificadas pelo AiResponseValidator.
    private static boolean corresponde(JsonNode valor, JsonNode schema) {
        return switch (schema.path("type").asText()) {
            case "object" -> valor.isObject() && objetoCorresponde(valor, schema);
            case "array" -> valor.isArray() && valor.valueStream().allMatch(item -> corresponde(item, schema.path("items")));
            case "string" -> valor.isTextual() && (!schema.has("enum") || contem(schema.get("enum"), valor.asText()));
            case "integer" -> valor.isIntegralNumber() && valor.canConvertToInt();
            case "number" -> valor.isNumber() && Double.isFinite(valor.asDouble());
            case "boolean" -> valor.isBoolean();
            default -> throw new IllegalStateException("Tipo não suportado no contrato de IA.");
        };
    }

    private static boolean objetoCorresponde(JsonNode objeto, JsonNode schema) {
        JsonNode propriedades = schema.path("properties");
        JsonNode obrigatorios = schema.path("required");
        for (JsonNode campo : obrigatorios) {
            if (!objeto.hasNonNull(campo.asText())) return false;
        }
        return objeto.properties().stream().allMatch(campo ->
                propriedades.has(campo.getKey())
                        && (campo.getValue().isNull() || corresponde(campo.getValue(), propriedades.get(campo.getKey()))));
    }

    private static boolean contem(JsonNode valores, String texto) {
        return valores.valueStream().anyMatch(valor -> valor.asText().equals(texto));
    }

    private static String limparCercaMarkdown(String texto) {
        String limpo = texto.strip();
        if (limpo.startsWith("```") && limpo.endsWith("```")) {
            int fimCabecalho = limpo.indexOf('\n');
            if (fimCabecalho >= 0 && fimCabecalho < limpo.length() - 3) {
                String cabecalho = limpo.substring(0, fimCabecalho).strip();
                if (cabecalho.equals("```") || cabecalho.equalsIgnoreCase("```json")) {
                    return limpo.substring(fimCabecalho + 1, limpo.length() - 3).strip();
                }
            }
        }
        return limpo;
    }
}
