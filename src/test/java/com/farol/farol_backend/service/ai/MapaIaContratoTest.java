package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class MapaIaContratoTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void schemaCobreTodosOsCamposETiposDosRecords() {
        conferirTipo(MapaIaResponseDTO.class, MapaIaContrato.schema(true));
    }

    @Test
    void varianteEstritaMantemOsOpcionaisComoCamposAnulaveis() {
        JsonNode schema = MapaIaContrato.schemaEstrito(true);
        conferirObjetosEstritos(schema);
        JsonNode ilha = schema.path("properties").path("ilhas").path("items");
        assertEquals(mapper.readTree("[\"object\",\"null\"]"), ilha.path("properties").path("quiz").path("type"));
        assertTrue(MapaIaContrato.schema(false).at("/properties/ilhas/items/properties/quiz").isMissingNode());
        assertTrue(MapaIaContrato.schemaEstrito(false).at("/properties/ilhas/items/properties/quiz").isMissingNode());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{",
            "[]",
            "{}",
            "{\"titulo\":\"Mapa\",\"ilhas\":{}}",
            "{\"titulo\":\"Mapa\",\"ilhas\":[],\"extra\":true}",
            "{\"titulo\":\"Mapa\",\"ilhas\":[],\"prazoDias\":\"30\"}",
            "{\"titulo\":\"Mapa\",\"ilhas\":[{\"tempId\":\"a\",\"titulo\":\" \"}]}",
            "{\"titulo\":\"Mapa\",\"ilhas\":[null]}",
            "{\"titulo\":\"Mapa\",\"titulo\":\"Outro\",\"ilhas\":[]}",
            "{\"titulo\":\"Mapa\",\"ilhas\":[]} {\"extra\":true}"
    })
    void rejeitaJsonMalformadoOuIncompativel(String texto) {
        RuntimeException erro = assertThrows(RuntimeException.class, () -> MapaIaContrato.interpretar(mapper, texto, false));
        assertTrue(erro instanceof JacksonException || erro instanceof IllegalArgumentException);
    }

    @Test
    void mantemQuizValidoSomenteSeSolicitadoEDescartaQuizInvalido() {
        String texto = """
                {"titulo":"Trilha","ilhas":[
                    {"tempId":"a","titulo":"A","quiz":{"titulo":"Q","descricao":"Revise","perguntas":[]}},
                    {"tempId":"b","titulo":"B","quiz":{"perguntas":"inválidas"}},
                    {"tempId":"c","titulo":"C","quiz":null}
                ]}
                """;
        var comQuiz = MapaIaContrato.interpretar(mapper, texto, true);
        assertNotNull(comQuiz.ilhas().getFirst().quiz()); // O validador de domínio avalia a quantidade de perguntas.
        assertNull(comQuiz.ilhas().get(1).quiz());
        assertNull(comQuiz.ilhas().get(2).quiz());
        assertTrue(MapaIaContrato.interpretar(mapper, texto, false).ilhas().stream().allMatch(ilha -> ilha.quiz() == null));
    }

    private static void conferirTipo(Type tipo, JsonNode schema) {
        if (tipo instanceof ParameterizedType lista) {
            assertEquals("array", schema.path("type").asText());
            conferirTipo(lista.getActualTypeArguments()[0], schema.path("items"));
            return;
        }
        Class<?> classe = (Class<?>) tipo;
        if (classe.isRecord()) {
            assertEquals("object", schema.path("type").asText());
            var campos = classe.getRecordComponents();
            var propriedades = schema.path("properties");
            assertEquals(Arrays.stream(campos).map(RecordComponent::getName).collect(Collectors.toSet()),
                    new HashSet<>(propriedades.propertyNames()), classe.getSimpleName());
            for (var campo : campos) conferirTipo(campo.getGenericType(), propriedades.path(campo.getName()));
        } else {
            String esperado = switch (classe.getSimpleName()) {
                case "String" -> "string";
                case "Integer" -> "integer";
                case "Double" -> "number";
                case "Boolean" -> "boolean";
                case "JsonNode" -> "object";
                default -> throw new AssertionError("Tipo inesperado no DTO: " + classe);
            };
            assertEquals(esperado, schema.path("type").asText());
        }
    }

    private static void conferirObjetosEstritos(JsonNode schema) {
        if (schema.has("properties")) {
            Set<String> requeridos = schema.path("required").valueStream().map(JsonNode::asText)
                    .collect(Collectors.toSet());
            assertEquals(new HashSet<>(schema.path("properties").propertyNames()), requeridos);
            assertFalse(schema.path("additionalProperties").asBoolean(true));
            schema.path("properties").forEach(MapaIaContratoTest::conferirObjetosEstritos);
        }
        if (schema.has("items")) conferirObjetosEstritos(schema.path("items"));
    }
}
