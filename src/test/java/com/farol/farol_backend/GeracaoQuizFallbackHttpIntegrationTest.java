package com.farol.farol_backend;

import com.farol.farol_backend.model.StatusUsuario;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.security.JwtService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "farol.ai.mock-enabled=false",
        "farol.ai.provider-order=nvidia,zai,openrouter",
        "farol.ai.max-attempts=4",
        "farol.ai.total-timeout-seconds=4",
        "farol.ai.nvidia.api-keys=chave-nvidia-de-teste",
        "farol.ai.nvidia.models=lento,nvidia/nemotron-3.5-bolt-e4b",
        "farol.ai.zai.api-keys=chave-zai-de-teste",
        "farol.ai.zai.models=glm-4.7-flash",
        "farol.ai.openrouter.api-keys=chave-openrouter-de-teste",
        "farol.ai.openrouter.models=principal,reserva"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Timeout(10)
class GeracaoQuizFallbackHttpIntegrationTest {
    private static final ObjectMapper JSON_PROVEDOR = new ObjectMapper();
    private static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    private record Chamada(String nome, JsonNode pedido) {}

    private static final ConcurrentLinkedQueue<Chamada> CHAMADAS = new ConcurrentLinkedQueue<>();
    private static final AtomicBoolean OPENROUTER_LENTO = new AtomicBoolean();
    private static final AtomicBoolean ZAI_DISPONIVEL = new AtomicBoolean();
    private static final String MAPA = """
            {"titulo":"Java","ilhas":[
              {"tempId":"tipos","titulo":"Tipos de dados","quiz":{
                "titulo":"Tipos primitivos","descricao":"Revise os tipos de dados.",
                "perguntas":[
                  {"enunciado":"Qual é o tipo para um valor verdadeiro ou falso?",
                   "alternativas":[{"texto":"int"},{"texto":"boolean"},{"texto":"double"},{"texto":"char"}],
                   "alternativaCorretaIndice":1,"explicacao":"boolean representa verdadeiro ou falso."},
                  {"enunciado":"Qual tipo guarda um número inteiro de 32 bits?",
                   "alternativas":[{"texto":"boolean"},{"texto":"int"},{"texto":"double"},{"texto":"char"}],
                   "alternativaCorretaIndice":1,"explicacao":"int guarda inteiros de 32 bits."},
                  {"enunciado":"Qual tipo guarda um caractere?",
                   "alternativas":[{"texto":"float"},{"texto":"char"},{"texto":"long"},{"texto":"boolean"}],
                   "alternativaCorretaIndice":1,"explicacao":"char representa uma unidade UTF-16."}
                ]
              }},
              {"tempId":"pratica","titulo":"Prática","quiz":{"perguntas":"formato incorreto"}},
              {"tempId":"setup","titulo":"Preparação do ambiente"}
            ]}
            """;
    private static final HttpServer PROVEDORES = iniciarProvedores();

    @Autowired private MockMvc http;
    @Autowired private ObjectMapper json;
    @Autowired private JwtService jwt;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private JdbcTemplate jdbc;

    private String email;
    private String auth;

    @DynamicPropertySource
    static void endpoints(DynamicPropertyRegistry registry) {
        String base = "http://127.0.0.1:" + PROVEDORES.getAddress().getPort();
        registry.add("farol.ai.nvidia.base-url", () -> base + "/nvidia");
        registry.add("farol.ai.zai.base-url", () -> base + "/zai");
        registry.add("farol.ai.openrouter.base-url", () -> base + "/openrouter");
    }

    @BeforeEach
    void prepararTeste() {
        CHAMADAS.clear();
        OPENROUTER_LENTO.set(false);
        ZAI_DISPONIVEL.set(false);
        email = "quiz-" + UUID.randomUUID() + "@test.invalid";
        Usuario usuario = new Usuario();
        usuario.setNome("Estudante de teste");
        usuario.setEmail(email);
        usuario.setSenhaHash("hash-apenas-para-o-teste");
        usuario.setDataNascimento(LocalDate.of(2000, 1, 1));
        usuario.setStatus(StatusUsuario.ATIVO);
        usuario.setEmailVerificado(true);
        LocalDateTime agora = LocalDateTime.now();
        usuario.setCriadoEm(agora);
        usuario.setAtualizadoEm(agora);
        usuarios.saveAndFlush(usuario);
        auth = "Bearer " + jwt.gerarToken(email);
    }

    @AfterEach
    void limparUsuarioDeTeste() {
        jdbc.update("""
                DELETE s FROM solicitacoes_ia s JOIN usuarios u ON u.id = s.usuario_id WHERE u.email = ?
                """, email);
        jdbc.update("delete from usuarios where email = ?", email);
    }

    @AfterAll
    static void fecharProvedores() {
        PROVEDORES.stop(0);
        EXECUTOR.shutdownNow();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void geraMapaComOuSemQuizDepoisDeTimeoutEJsonIncompleto(boolean gerarQuizzes) throws Exception {
        JsonNode mapa = ler(gerarMapa(gerarQuizzes)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.etapas", hasSize(3))));
        conferirFallback(gerarQuizzes);
        long etapaComQuiz = mapa.path("etapas").path(0).path("id").asLong();
        for (int i = 1; i < 3; i++) {
            long etapaId = mapa.path("etapas").path(i).path("id").asLong();
            listarQuizzes(etapaId).andExpect(jsonPath("$", hasSize(0)));
        }

        JsonNode quizzes = ler(listarQuizzes(etapaComQuiz).andExpect(jsonPath("$", hasSize(gerarQuizzes ? 1 : 0))));
        if (gerarQuizzes) {
            conferirTentativa(quizzes.path(0).path("id").asLong());
        }
    }

    @Test
    void gravaMapaComQuizSeZaiResponderAntesDoOpenRouter() throws Exception {
        ZAI_DISPONIVEL.set(true);
        JsonNode mapa = ler(gerarMapa(true)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.etapas", hasSize(3))));
        List<Chamada> chamadas = List.copyOf(CHAMADAS);
        assertEquals(List.of("nvidia:lento", "nvidia:nvidia/nemotron-3.5-bolt-e4b", "zai"),
                chamadas.stream().map(Chamada::nome).toList());
        assertEquals("glm-4.7-flash", chamadas.getLast().pedido().path("model").asText());

        long etapaId = mapa.path("etapas").path(0).path("id").asLong();
        JsonNode quizzes = ler(listarQuizzes(etapaId).andExpect(jsonPath("$", hasSize(1))));
        conferirTentativa(quizzes.path(0).path("id").asLong());
    }

    @Test
    void encerraQuandoARespostaDoUltimoProvedorTambemNaoTermina() throws Exception {
        OPENROUTER_LENTO.set(true);
        gerarMapa(true).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("AI_TEMPORARILY_UNAVAILABLE"));
        conferirFallback(true);
        http.perform(get("/api/objetivos/arvore").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        assertEquals("FALHOU", jdbc.queryForObject("""
                SELECT s.status FROM solicitacoes_ia s JOIN usuarios u ON u.id = s.usuario_id WHERE u.email = ?
                """, String.class, email));
    }

    private void conferirFallback(boolean gerarQuizzes) {
        List<Chamada> chamadas = new ArrayList<>(CHAMADAS);
        assertEquals(List.of("nvidia:lento", "nvidia:nvidia/nemotron-3.5-bolt-e4b", "zai", "openrouter"),
                chamadas.stream().map(Chamada::nome).toList());
        JsonNode pedidoBolt = chamadas.get(1).pedido();
        if (gerarQuizzes) {
            assertEquals(4096, pedidoBolt.path("max_tokens").asInt());
            assertFalse(pedidoBolt.path("chat_template_kwargs").path("enable_thinking").asBoolean(true));
        } else {
            assertTrue(pedidoBolt.path("max_tokens").isMissingNode());
        }
        JsonNode pedido = chamadas.getLast().pedido();
        assertEquals("principal", pedido.path("models").path(0).asText());
        String instrucao = pedido.path("messages").path(0).path("content").asText();
        assertTrue(instrucao.contains("\"ilhas\":{\"type\":\"array\""));
        assertEquals(gerarQuizzes, instrucao.contains("alternativaCorretaIndice"));
        assertTrue(pedido.path("messages").path(1).path("content").asText()
                .contains(gerarQuizzes ? "Generate quizzes: yes" : "Generate quizzes: no"));
    }

    private ResultActions gerarMapa(boolean gerarQuizzes) throws Exception {
        return http.perform(post("/api/objetivos/gerar").header("Authorization", auth)
                .contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("titulo", "Aprender Java", "gerarQuizzes", gerarQuizzes))));
    }

    private ResultActions listarQuizzes(long etapaId) throws Exception {
        return http.perform(get("/api/etapas/{id}/quizzes", etapaId).header("Authorization", auth))
                .andExpect(status().isOk());
    }

    private void conferirTentativa(long quizId) throws Exception {
        JsonNode quiz = ler(http.perform(get("/api/quizzes/{id}", quizId).header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perguntas[0].alternativaCorretaId").doesNotExist())
                .andExpect(jsonPath("$.perguntas[0].explicacao").doesNotExist()));
        List<Map<String, String>> respostas = new ArrayList<>();
        for (JsonNode pergunta : quiz.path("perguntas")) {
            respostas.add(Map.of("perguntaId", pergunta.path("id").asText(),
                    "alternativaId", pergunta.path("alternativas").path(1).path("id").asText()));
        }
        String resposta = json.writeValueAsString(Map.of("respostas", respostas));

        http.perform(post("/api/quizzes/{id}/tentativas", quizId).header("Authorization", auth)
                        .contentType(APPLICATION_JSON).content(resposta))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.acertos").value(3));
        http.perform(get("/api/quizzes/{id}/tentativas", quizId).header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
    }

    private JsonNode ler(ResultActions resposta) throws Exception {
        return json.readTree(resposta.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private static HttpServer iniciarProvedores() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servidor.setExecutor(EXECUTOR);
            servidor.createContext("/nvidia", exchange -> {
                try (exchange) {
                    JsonNode pedido = JSON_PROVEDOR.readTree(exchange.getRequestBody());
                    String modelo = pedido.path("model").asText();
                    CHAMADAS.add(new Chamada("nvidia:" + modelo, pedido));
                    if (modelo.equals("lento")) {
                        enviarRespostaSemFim(exchange);
                    } else {
                        responder(exchange, """
                                {"choices":[{"finish_reason":"length","message":{"content":"{"}}]}
                                """);
                    }
                }
            });
            servidor.createContext("/openrouter", exchange -> {
                try (exchange) {
                    CHAMADAS.add(new Chamada("openrouter", JSON_PROVEDOR.readTree(exchange.getRequestBody())));
                    if (OPENROUTER_LENTO.get()) {
                        enviarRespostaSemFim(exchange);
                    } else {
                        responder(exchange, respostaDeMapa("reserva"));
                    }
                }
            });
            servidor.createContext("/zai", exchange -> {
                try (exchange) {
                    CHAMADAS.add(new Chamada("zai", JSON_PROVEDOR.readTree(exchange.getRequestBody())));
                    if (ZAI_DISPONIVEL.get()) {
                        responder(exchange, respostaDeMapa("glm-4.7-flash"));
                    } else {
                        responder(exchange, 400, """
                                {"error":{"code":"1211","message":"model unavailable"}}
                                """);
                    }
                }
            });
            servidor.start();
            return servidor;
        } catch (IOException erro) {
            throw new UncheckedIOException(erro);
        }
    }

    private static void responder(HttpExchange exchange, String corpo) throws IOException {
        responder(exchange, 200, corpo);
    }

    private static String respostaDeMapa(String modelo) {
        return JSON_PROVEDOR.writeValueAsString(Map.of(
                "model", modelo, "choices", List.of(Map.of("message", Map.of("content", MAPA)))));
    }

    private static void responder(HttpExchange exchange, int status, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static void enviarRespostaSemFim(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, 0);
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        try {
            // Há atividade no socket, mas nunca chega um corpo completo dentro do prazo do Farol.
            while (System.nanoTime() < limite) {
                exchange.getResponseBody().write(' ');
                exchange.getResponseBody().flush();
                Thread.sleep(50);
            }
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
        } catch (IOException canceladaPeloCliente) {
            // O cliente pode fechar a conexão assim que a tentativa expira.
        }
    }
}
