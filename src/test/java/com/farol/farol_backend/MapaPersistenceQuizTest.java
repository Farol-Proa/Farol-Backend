package com.farol.farol_backend;

import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.model.Quiz;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.service.MapaArvoreService;
import com.farol.farol_backend.service.ai.MapaPersistenceService;
import com.farol.farol_backend.service.ai.PlanoLimiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MapaPersistenceQuizTest {
    private static final String EMAIL = "gerador@farol.local";
    @Mock private UsuarioRepository usuarios;
    @Mock private ObjetivoRepository objetivos;
    @Mock private EtapaRepository etapas;
    @Mock private ConexaoEtapasRepository conexoes;
    @Mock private TopicoRepository topicos;
    @Mock private TarefaRepository tarefas;
    @Mock private PlanoLimiteService planos;
    @Mock private MapaArvoreService arvore;
    @Mock private QuizRepository quizzes;
    private ObjectMapper mapper;
    private MapaPersistenceService persistence;

    @BeforeEach
    void setUp() {
        mapper = new ObjectMapper();
        persistence = new MapaPersistenceService(usuarios, objetivos, etapas, conexoes, topicos, tarefas,
                planos, arvore, null, quizzes, mapper);
        Usuario usuario = new Usuario();
        usuario.setEmail(EMAIL);
        usuario.setEmailVerificado(true);
        when(usuarios.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(usuario));
        when(objetivos.save(any())).thenAnswer(call -> call.getArgument(0));
        when(etapas.save(any())).thenAnswer(call -> {
            var etapa = call.<com.farol.farol_backend.model.Etapa>getArgument(0);
            ReflectionTestUtils.setField(etapa, "id", 99L + System.identityHashCode(etapa));
            return etapa;
        });
    }

    private MapaIaResponseDTO.QuizIaDTO quizIa() {
        List<MapaIaResponseDTO.AlternativaIaDTO> alternativas = List.of(
                new MapaIaResponseDTO.AlternativaIaDTO("Resposta A"),
                new MapaIaResponseDTO.AlternativaIaDTO("Resposta B"),
                new MapaIaResponseDTO.AlternativaIaDTO("Resposta C"),
                new MapaIaResponseDTO.AlternativaIaDTO("Resposta D"));
        List<MapaIaResponseDTO.PerguntaIaDTO> perguntas = List.of(
                new MapaIaResponseDTO.PerguntaIaDTO("Qual resposta?", alternativas, 2, "A resposta C é a adequada."),
                new MapaIaResponseDTO.PerguntaIaDTO("Outra pergunta?", alternativas, 0, "A resposta A é a adequada."),
                new MapaIaResponseDTO.PerguntaIaDTO("Última pergunta?", alternativas, 3, "A resposta D é a adequada."));
        return new MapaIaResponseDTO.QuizIaDTO("Quiz da etapa", "Revisão do conteúdo", perguntas);
    }

    private MapaIaResponseDTO mapa(MapaIaResponseDTO.QuizIaDTO quiz) {
        List<MapaIaResponseDTO.IlhaIaDTO> ilhas = List.of(
                new MapaIaResponseDTO.IlhaIaDTO("i1", "Fundamentos", "Conteúdo útil", 0, 0.0, 0.0,
                        null, List.of(), List.of(), quiz),
                new MapaIaResponseDTO.IlhaIaDTO("i2", "Conclusão", "Etapa sem checagem", 1, 1.0, 0.0,
                        null, List.of(), List.of()));
        return new MapaIaResponseDTO("Objetivo", "Descrição", 30, ilhas, List.of());
    }

    @Test
    void persisteQuizSanitizadoComIdsPersistentesEChaveSeparada() throws Exception {
        persistence.persistirMapaGerado(mapa(quizIa()), EMAIL);

        ArgumentCaptor<Quiz> captor = ArgumentCaptor.forClass(Quiz.class);
        verify(quizzes).save(captor.capture());
        Quiz salvo = captor.getValue();
        assertEquals("Quiz da etapa", salvo.getTitulo());
        JsonNode publicas = mapper.readTree(salvo.getPerguntasJson());
        JsonNode chaves = mapper.readTree(salvo.getGabaritoJson());
        assertEquals(3, publicas.size());
        assertEquals(4, publicas.get(0).path("alternativas").size());
        assertFalse(salvo.getPerguntasJson().contains("alternativaCorreta"));
        assertFalse(salvo.getPerguntasJson().contains("explicacao"));
        String perguntaId = publicas.get(0).path("id").asText();
        String alternativaCorretaId = publicas.get(0).path("alternativas").get(2).path("id").asText();
        assertEquals(alternativaCorretaId, chaves.path(perguntaId).path("alternativaCorretaId").asText());
        assertTrue(chaves.path(perguntaId).path("explicacao").asText().contains("resposta C"));
        assertNotEquals(publicas.get(0).path("id").asText(), publicas.get(1).path("id").asText());
        assertNotEquals(publicas.get(0).path("alternativas").get(0).path("id").asText(),
                publicas.get(0).path("alternativas").get(1).path("id").asText());
    }

    @Test
    void naoPersisteQuizQuandoFlagDesativadaRemoveQuizSanitizado() {
        MapaIaResponseDTO sanitizedWithoutQuizzes = new com.farol.farol_backend.service.ai.AiResponseValidator(mapper)
                .validarESanitizar(mapa(quizIa()), "Objetivo", false);

        persistence.persistirMapaGerado(sanitizedWithoutQuizzes, EMAIL);

        verifyNoInteractions(quizzes);
    }
}
