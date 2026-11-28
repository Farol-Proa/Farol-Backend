package com.farol.farol_backend;

import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.service.ai.AiResponseValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AiResponseValidatorTest {

    private AiResponseValidator validator;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        validator = new AiResponseValidator(objectMapper);
    }

    @Test
    @DisplayName("Deve validar e sanitizar um mapa completo com sucesso")
    void deveValidarESanitizarMapaCompletoComSucesso() {
        ObjectNode conteudo = objectMapper.createObjectNode();
        conteudo.put("schemaVersion", 1);
        ArrayNode blocks = conteudo.putArray("blocks");
        ObjectNode b1 = blocks.addObject();
        b1.put("id", "blk-1");
        b1.put("type", "heading");
        b1.putObject("content").put("text", "Título da Ilha");

        MapaIaResponseDTO.IlhaIaDTO ilha1 = new MapaIaResponseDTO.IlhaIaDTO(
                "ilha-1", "Fundamentos", "Desc 1", 0, 100.0, 150.0, conteudo,
                List.of(new MapaIaResponseDTO.TopicoIaDTO("Tópico 1", "Desc", true)),
                List.of(new MapaIaResponseDTO.TarefaIaDTO("Tarefa 1", "Desc", true, 2))
        );

        MapaIaResponseDTO.IlhaIaDTO ilha2 = new MapaIaResponseDTO.IlhaIaDTO(
                "ilha-2", "Avançado", "Desc 2", 1, 400.0, 150.0, null,
                List.of(new MapaIaResponseDTO.TopicoIaDTO("Tópico 2", null, false)),
                List.of(new MapaIaResponseDTO.TarefaIaDTO("Tarefa 2", null, false, 5))
        );

        MapaIaResponseDTO bruto = new MapaIaResponseDTO(
                "Trilha Java", "Descrição geral", 45,
                List.of(ilha1, ilha2),
                List.of(new MapaIaResponseDTO.ConexaoIaDTO("ilha-1", "ilha-2"))
        );

        MapaIaResponseDTO resultado = validator.validarESanitizar(bruto, "Fallback");

        assertNotNull(resultado);
        assertEquals("Trilha Java", resultado.titulo());
        assertEquals("Descrição geral", resultado.descricao());
        assertEquals(45, resultado.prazoDias());
        assertEquals(2, resultado.ilhas().size());
        assertEquals(1, resultado.conexoes().size());
        assertEquals("ilha-1", resultado.conexoes().get(0).origemTempId());
        assertEquals("ilha-2", resultado.conexoes().get(0).destinoTempId());
    }

    @Test
    @DisplayName("Deve lançar exceção quando o mapa for nulo")
    void deveLancarExcecaoQuandoMapaForNulo() {
        assertThrows(IllegalArgumentException.class, () -> validator.validarESanitizar(null, "Fallback"));
    }

    @Test
    @DisplayName("Deve lançar exceção quando houver menos de 2 ilhas")
    void deveLancarExcecaoQuandoIlhasForemInsuficientes() {
        MapaIaResponseDTO bruto = new MapaIaResponseDTO(
                "Trilha", "Desc", 30,
                List.of(new MapaIaResponseDTO.IlhaIaDTO("i1", "Única", "Desc", 0, 0.0, 0.0, null, List.of(), List.of())),
                List.of()
        );

        assertThrows(IllegalArgumentException.class, () -> validator.validarESanitizar(bruto, "Fallback"));
    }

    @Test
    @DisplayName("Deve descartar conexões com auto-referência e duplicatas")
    void deveDescartarConexoesComAutoReferenciaEDuplicadas() {
        MapaIaResponseDTO.IlhaIaDTO i1 = new MapaIaResponseDTO.IlhaIaDTO("i1", "Ilha 1", "D", 0, 0.0, 0.0, null, List.of(), List.of());
        MapaIaResponseDTO.IlhaIaDTO i2 = new MapaIaResponseDTO.IlhaIaDTO("i2", "Ilha 2", "D", 1, 0.0, 0.0, null, List.of(), List.of());

        MapaIaResponseDTO bruto = new MapaIaResponseDTO(
                "Trilha", "Desc", 30,
                List.of(i1, i2),
                List.of(
                        new MapaIaResponseDTO.ConexaoIaDTO("i1", "i1"), // auto-referência
                        new MapaIaResponseDTO.ConexaoIaDTO("i1", "i2"), // válida
                        new MapaIaResponseDTO.ConexaoIaDTO("i2", "i1")  // duplicata não direcional
                )
        );

        MapaIaResponseDTO resultado = validator.validarESanitizar(bruto, "Fallback");

        assertEquals(1, resultado.conexoes().size());
        assertEquals("i1", resultado.conexoes().get(0).origemTempId());
        assertEquals("i2", resultado.conexoes().get(0).destinoTempId());
    }

    @Test
    @DisplayName("Deve descartar conexões que apontam para nós inexistentes")
    void deveDescartarConexoesComNosInexistentes() {
        MapaIaResponseDTO.IlhaIaDTO i1 = new MapaIaResponseDTO.IlhaIaDTO("i1", "Ilha 1", "D", 0, 0.0, 0.0, null, List.of(), List.of());
        MapaIaResponseDTO.IlhaIaDTO i2 = new MapaIaResponseDTO.IlhaIaDTO("i2", "Ilha 2", "D", 1, 0.0, 0.0, null, List.of(), List.of());

        MapaIaResponseDTO bruto = new MapaIaResponseDTO(
                "Trilha", "Desc", 30,
                List.of(i1, i2),
                List.of(
                        new MapaIaResponseDTO.ConexaoIaDTO("i1", "i999"), // i999 não existe
                        new MapaIaResponseDTO.ConexaoIaDTO("i1", "i2")
                )
        );

        MapaIaResponseDTO resultado = validator.validarESanitizar(bruto, "Fallback");

        assertEquals(1, resultado.conexoes().size());
        assertEquals("i1", resultado.conexoes().get(0).origemTempId());
        assertEquals("i2", resultado.conexoes().get(0).destinoTempId());
    }

    @Test
    @DisplayName("Deve gerar conexões sequenciais padrão se a IA não enviar conexões válidas")
    void deveGerarConexoesSequenciaisSeIaNaoEnviarConexoesValidas() {
        MapaIaResponseDTO.IlhaIaDTO i1 = new MapaIaResponseDTO.IlhaIaDTO("i1", "Ilha 1", "D", 0, 0.0, 0.0, null, List.of(), List.of());
        MapaIaResponseDTO.IlhaIaDTO i2 = new MapaIaResponseDTO.IlhaIaDTO("i2", "Ilha 2", "D", 1, 0.0, 0.0, null, List.of(), List.of());
        MapaIaResponseDTO.IlhaIaDTO i3 = new MapaIaResponseDTO.IlhaIaDTO("i3", "Ilha 3", "D", 2, 0.0, 0.0, null, List.of(), List.of());

        MapaIaResponseDTO bruto = new MapaIaResponseDTO(
                "Trilha", "Desc", 30,
                List.of(i1, i2, i3),
                null // sem conexões
        );

        MapaIaResponseDTO resultado = validator.validarESanitizar(bruto, "Fallback");

        assertEquals(2, resultado.conexoes().size());
        assertEquals("i1", resultado.conexoes().get(0).origemTempId());
        assertEquals("i2", resultado.conexoes().get(0).destinoTempId());
        assertEquals("i2", resultado.conexoes().get(1).origemTempId());
        assertEquals("i3", resultado.conexoes().get(1).destinoTempId());
    }

    @Test
    @DisplayName("Deve truncar títulos excessivamente longos")
    void deveTruncarTitulosExcessivamenteLongos() {
        String tituloLongo = "A".repeat(250);
        MapaIaResponseDTO.IlhaIaDTO i1 = new MapaIaResponseDTO.IlhaIaDTO("i1", tituloLongo, "D", 0, 0.0, 0.0, null, List.of(), List.of());
        MapaIaResponseDTO.IlhaIaDTO i2 = new MapaIaResponseDTO.IlhaIaDTO("i2", "Ilha 2", "D", 1, 0.0, 0.0, null, List.of(), List.of());

        MapaIaResponseDTO bruto = new MapaIaResponseDTO(tituloLongo, "Desc", 30, List.of(i1, i2), List.of());

        MapaIaResponseDTO resultado = validator.validarESanitizar(bruto, "Fallback");

        assertEquals(180, resultado.titulo().length());
        assertEquals(180, resultado.ilhas().get(0).titulo().length());
    }

    @Test
    @DisplayName("Deve manter quizzes válidos, omitir ausentes/inválidos e obedecer gerarQuizzes=false")
    void deveValidarQuizOpcionalERespeitarFlag() {
        List<MapaIaResponseDTO.AlternativaIaDTO> alternativas = List.of(
                new MapaIaResponseDTO.AlternativaIaDTO("A"), new MapaIaResponseDTO.AlternativaIaDTO("B"),
                new MapaIaResponseDTO.AlternativaIaDTO("C"), new MapaIaResponseDTO.AlternativaIaDTO("D"));
        MapaIaResponseDTO.PerguntaIaDTO pergunta = new MapaIaResponseDTO.PerguntaIaDTO(
                "Qual opção?", alternativas, 1, "A opção B aplica o conceito corretamente.");
        MapaIaResponseDTO.QuizIaDTO valido = new MapaIaResponseDTO.QuizIaDTO("Revisão", "Confira o aprendizado.",
                List.of(pergunta, pergunta, pergunta));
        MapaIaResponseDTO.QuizIaDTO invalido = new MapaIaResponseDTO.QuizIaDTO("Inválido", "Descrição",
                List.of(new MapaIaResponseDTO.PerguntaIaDTO("Pergunta", alternativas.subList(0, 3), 0, "Explicação")));
        MapaIaResponseDTO.IlhaIaDTO comQuiz = new MapaIaResponseDTO.IlhaIaDTO(
                "i1", "Fundamentos", "Desc", 0, 0.0, 0.0, null, List.of(), List.of(), valido);
        MapaIaResponseDTO.IlhaIaDTO semQuiz = new MapaIaResponseDTO.IlhaIaDTO(
                "i2", "Prática", "Desc", 1, 1.0, 0.0, null, List.of(), List.of());
        MapaIaResponseDTO.IlhaIaDTO quizInvalido = new MapaIaResponseDTO.IlhaIaDTO(
                "i3", "Resumo", "Desc", 2, 2.0, 0.0, null, List.of(), List.of(), invalido);
        MapaIaResponseDTO bruto = new MapaIaResponseDTO("Trilha", "Desc", 30,
                List.of(comQuiz, semQuiz, quizInvalido), List.of());

        MapaIaResponseDTO comQuizzes = validator.validarESanitizar(bruto, "Trilha", true);
        assertNotNull(comQuizzes.ilhas().get(0).quiz());
        assertNull(comQuizzes.ilhas().get(1).quiz());
        assertNull(comQuizzes.ilhas().get(2).quiz());

        MapaIaResponseDTO semQuizzes = validator.validarESanitizar(bruto, "Trilha", false);
        assertTrue(semQuizzes.ilhas().stream().allMatch(i -> i.quiz() == null));
        MapaIaResponseDTO flagPadrao = validator.validarESanitizar(bruto, "Trilha");
        assertTrue(flagPadrao.ilhas().stream().allMatch(i -> i.quiz() == null));
    }
}
