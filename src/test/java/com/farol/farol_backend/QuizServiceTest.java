package com.farol.farol_backend;

import com.farol.farol_backend.dto.QuizDTOs;
import com.farol.farol_backend.model.Quiz;
import com.farol.farol_backend.model.TentativaQuiz;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.QuizRepository;
import com.farol.farol_backend.repository.TentativaQuizRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.QuizService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuizServiceTest {
    private static final String EMAIL = "estudante@farol.local";
    private static final String PERGUNTAS = """
            [
              {"id":"q1","enunciado":"Pergunta 1","alternativas":[{"id":"q1a1","texto":"A"},{"id":"q1a2","texto":"B"},{"id":"q1a3","texto":"C"},{"id":"q1a4","texto":"D"}]},
              {"id":"q2","enunciado":"Pergunta 2","alternativas":[{"id":"q2a1","texto":"A"},{"id":"q2a2","texto":"B"},{"id":"q2a3","texto":"C"},{"id":"q2a4","texto":"D"}]},
              {"id":"q3","enunciado":"Pergunta 3","alternativas":[{"id":"q3a1","texto":"A"},{"id":"q3a2","texto":"B"},{"id":"q3a3","texto":"C"},{"id":"q3a4","texto":"D"}]}
            ]
            """;
    private static final String GABARITO = """
            {"q1":{"alternativaCorretaId":"q1a2","explicacao":"B é correta."},"q2":{"alternativaCorretaId":"q2a3","explicacao":"C é correta."},"q3":{"alternativaCorretaId":"q3a1","explicacao":"A é correta."}}
            """;

    @Mock private QuizRepository quizzes;
    @Mock private TentativaQuizRepository tentativas;
    @Mock private EtapaRepository etapas;
    @Mock private UsuarioRepository usuarios;
    private QuizService service;

    @BeforeEach
    void setUp() { service = new QuizService(quizzes, tentativas, etapas, usuarios, new ObjectMapper()); }

    private Quiz quiz() {
        Quiz quiz = new Quiz();
        ReflectionTestUtils.setField(quiz, "id", 42L);
        quiz.setTitulo("Revisão de Java");
        quiz.setDescricao("Consolide os conceitos.");
        quiz.setPerguntasJson(PERGUNTAS);
        quiz.setGabaritoJson(GABARITO);
        return quiz;
    }

    @Test
    void detalheExibePerguntasEAlternativasSemGabarito() throws Exception {
        when(quizzes.findByIdAndEtapa_Objetivo_Usuario_Email(42L, EMAIL)).thenReturn(Optional.of(quiz()));

        QuizDTOs.Detalhe detalhe = service.buscar(42L, EMAIL);
        String json = new ObjectMapper().writeValueAsString(detalhe);

        assertEquals(3, detalhe.perguntas().size());
        assertEquals(4, detalhe.perguntas().getFirst().alternativas().size());
        assertFalse(json.contains("alternativaCorretaId"));
        assertFalse(json.contains("explicacao"));
    }

    @Test
    void corrigeNoServidorRegistraHistoricoECalculaPontuacao() {
        Quiz quiz = quiz();
        Usuario usuario = new Usuario();
        usuario.setEmail(EMAIL);
        when(quizzes.findByIdAndEtapa_Objetivo_Usuario_Email(42L, EMAIL)).thenReturn(Optional.of(quiz));
        when(usuarios.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(usuario));
        when(tentativas.save(any(TentativaQuiz.class))).thenAnswer(invocation -> {
            TentativaQuiz tentativa = invocation.getArgument(0);
            ReflectionTestUtils.setField(tentativa, "id", 83L);
            ReflectionTestUtils.setField(tentativa, "enviadoEm", LocalDateTime.parse("2026-11-28T12:00:00"));
            return tentativa;
        });

        QuizDTOs.Resultado resultado = service.enviar(42L, new QuizDTOs.EnviarTentativa(List.of(
                new QuizDTOs.Resposta("q1", "q1a2"),
                new QuizDTOs.Resposta("q2", "q2a1"),
                new QuizDTOs.Resposta("q3", "q3a1"))), EMAIL);

        assertEquals(83L, resultado.id());
        assertEquals(new BigDecimal("66.67"), resultado.pontuacao());
        assertEquals(2, resultado.acertos());
        assertEquals(3, resultado.totalPerguntas());
        assertEquals("q2a3", resultado.correcoes().get(1).alternativaCorretaId());
        assertFalse(resultado.correcoes().get(1).correta());
        assertEquals("C é correta.", resultado.correcoes().get(1).explicacao());
        verify(tentativas).save(argThat(t -> t.getUsuario() == usuario
                && t.getRespostasJson().contains("q2a1")
                && t.getResultadoJson().contains("q2a3")
                && t.getAcertos() == 2 && t.getTotalPerguntas() == 3));

        when(tentativas.findByQuiz_IdAndUsuario_EmailOrderByEnviadoEmDesc(42L, EMAIL))
                .thenReturn(List.of(tentativasSalvaFake(quiz, usuario)));
        List<QuizDTOs.Historico> historico = service.historico(42L, EMAIL);
        assertEquals(1, historico.size());
        assertEquals(83L, historico.getFirst().id());
        assertEquals(new BigDecimal("66.67"), historico.getFirst().pontuacao());
    }

    private TentativaQuiz tentativasSalvaFake(Quiz quiz, Usuario usuario) {
        TentativaQuiz tentativa = new TentativaQuiz();
        ReflectionTestUtils.setField(tentativa, "id", 83L);
        tentativa.setQuiz(quiz);
        tentativa.setUsuario(usuario);
        tentativa.setPontuacao(new BigDecimal("66.67"));
        tentativa.setAcertos(2);
        tentativa.setTotalPerguntas(3);
        ReflectionTestUtils.setField(tentativa, "enviadoEm", LocalDateTime.parse("2026-11-28T12:00:00"));
        return tentativa;
    }

    @Test
    void rejeitaRespostasDuplicadasAusentesEDaOutraQuestao() {
        when(quizzes.findByIdAndEtapa_Objetivo_Usuario_Email(42L, EMAIL)).thenReturn(Optional.of(quiz()));
        QuizDTOs.EnviarTentativa duplicada = new QuizDTOs.EnviarTentativa(List.of(
                new QuizDTOs.Resposta("q1", "q1a1"), new QuizDTOs.Resposta("q1", "q1a2"),
                new QuizDTOs.Resposta("q3", "q3a1")));
        ResponseStatusException duplicadaErro = assertThrows(ResponseStatusException.class,
                () -> service.enviar(42L, duplicada, EMAIL));
        assertEquals(HttpStatus.BAD_REQUEST, duplicadaErro.getStatusCode());

        QuizDTOs.EnviarTentativa ausente = new QuizDTOs.EnviarTentativa(List.of(
                new QuizDTOs.Resposta("q1", "q1a1"), new QuizDTOs.Resposta("q2", "q2a1")));
        ResponseStatusException ausenteErro = assertThrows(ResponseStatusException.class,
                () -> service.enviar(42L, ausente, EMAIL));
        assertEquals(HttpStatus.BAD_REQUEST, ausenteErro.getStatusCode());

        QuizDTOs.EnviarTentativa alternativaDeOutraQuestao = new QuizDTOs.EnviarTentativa(List.of(
                new QuizDTOs.Resposta("q1", "q2a1"), new QuizDTOs.Resposta("q2", "q2a1"),
                new QuizDTOs.Resposta("q3", "q3a1")));
        ResponseStatusException alternativaErro = assertThrows(ResponseStatusException.class,
                () -> service.enviar(42L, alternativaDeOutraQuestao, EMAIL));
        assertEquals(HttpStatus.BAD_REQUEST, alternativaErro.getStatusCode());
        verifyNoInteractions(usuarios, tentativas);
    }

    @Test
    void quizDeOutroUsuarioFicaOcultoEHistoricoNaoPodeSerConsultado() {
        when(quizzes.findByIdAndEtapa_Objetivo_Usuario_Email(42L, EMAIL)).thenReturn(Optional.empty());
        ResponseStatusException erro = assertThrows(ResponseStatusException.class, () -> service.buscar(42L, EMAIL));
        assertEquals(HttpStatus.NOT_FOUND, erro.getStatusCode());
        assertThrows(ResponseStatusException.class, () -> service.historico(42L, EMAIL));
        verifyNoInteractions(tentativas);
    }

    @Test
    void usuarioNaoListaQuizDeIlhaDeOutroMapa() {
        when(etapas.existsByIdAndObjetivoUsuarioEmail(888L, EMAIL)).thenReturn(false);

        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> service.listar(888L, EMAIL));

        assertEquals(HttpStatus.NOT_FOUND, erro.getStatusCode());
        verifyNoInteractions(quizzes);
    }
}
