package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.QuizDTOs;
import com.farol.farol_backend.model.Quiz;
import com.farol.farol_backend.model.TentativaQuiz;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.QuizRepository;
import com.farol.farol_backend.repository.TentativaQuizRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class QuizService {
    private final QuizRepository quizzes;
    private final TentativaQuizRepository tentativas;
    private final EtapaRepository etapas;
    private final UsuarioRepository usuarios;
    private final ObjectMapper mapper;

    public QuizService(QuizRepository quizzes, TentativaQuizRepository tentativas, EtapaRepository etapas,
                       UsuarioRepository usuarios, ObjectMapper mapper) {
        this.quizzes = quizzes;
        this.tentativas = tentativas;
        this.etapas = etapas;
        this.usuarios = usuarios;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<QuizDTOs.Lista> listar(Long etapaId, String email) {
        if (!etapas.existsByIdAndObjetivoUsuarioEmail(etapaId, email)) {
            throw naoEncontrado("Ilha não encontrada.");
        }
        return quizzes.findByEtapa_IdAndEtapa_Objetivo_Usuario_EmailOrderByIdAsc(etapaId, email).stream()
                .map(quiz -> new QuizDTOs.Lista(quiz.getId(), quiz.getTitulo(), quiz.getDescricao(),
                        perguntas(quiz).size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public QuizDTOs.Detalhe buscar(Long quizId, String email) {
        Quiz quiz = quizDoUsuario(quizId, email);
        List<QuizDTOs.Pergunta> perguntas = new ArrayList<>();
        for (JsonNode pergunta : perguntas(quiz)) {
            List<QuizDTOs.Alternativa> alternativas = new ArrayList<>();
            for (JsonNode alternativa : pergunta.path("alternativas")) {
                alternativas.add(new QuizDTOs.Alternativa(
                        alternativa.path("id").asText(), alternativa.path("texto").asText()));
            }
            perguntas.add(new QuizDTOs.Pergunta(pergunta.path("id").asText(),
                    pergunta.path("enunciado").asText(), alternativas));
        }
        // Gabarito está em outra coluna e não é lido durante as consultas públicas.
        return new QuizDTOs.Detalhe(quiz.getId(), quiz.getTitulo(), quiz.getDescricao(), perguntas);
    }

    @Transactional
    public QuizDTOs.Resultado enviar(Long quizId, QuizDTOs.EnviarTentativa request, String email) {
        Quiz quiz = quizDoUsuario(quizId, email);
        List<JsonNode> questoes = perguntas(quiz);
        if (request == null || request.respostas() == null || request.respostas().size() != questoes.size()) {
            throw entradaInvalida("Envie exatamente uma resposta para cada pergunta.");
        }

        Map<String, String> respostasPorPergunta = new HashMap<>();
        for (QuizDTOs.Resposta resposta : request.respostas()) {
            if (resposta == null || vazio(resposta.perguntaId()) || vazio(resposta.alternativaId())) {
                throw entradaInvalida("Cada resposta precisa informar perguntaId e alternativaId.");
            }
            if (respostasPorPergunta.putIfAbsent(resposta.perguntaId(), resposta.alternativaId()) != null) {
                throw entradaInvalida("Não envie respostas duplicadas para a mesma pergunta.");
            }
        }

        JsonNode gabarito = lerGabarito(quiz);
        ArrayNode respostasJson = mapper.createArrayNode();
        ArrayNode correcoesJson = mapper.createArrayNode();
        List<QuizDTOs.Correcao> correcoes = new ArrayList<>();
        int acertos = 0;

        for (JsonNode pergunta : questoes) {
            String perguntaId = pergunta.path("id").asText();
            String alternativaSelecionadaId = respostasPorPergunta.remove(perguntaId);
            if (alternativaSelecionadaId == null) {
                throw entradaInvalida("Falta responder uma ou mais perguntas.");
            }
            boolean alternativaExiste = false;
            for (JsonNode alternativa : pergunta.path("alternativas")) {
                if (alternativaSelecionadaId.equals(alternativa.path("id").asText())) {
                    alternativaExiste = true;
                    break;
                }
            }
            JsonNode chave = gabarito.path(perguntaId);
            if (!alternativaExiste || chave.isMissingNode()) {
                throw entradaInvalida("Uma pergunta ou alternativa não pertence a este quiz.");
            }
            String corretaId = chave.path("alternativaCorretaId").asText();
            boolean correta = alternativaSelecionadaId.equals(corretaId);
            if (correta) acertos++;

            ObjectNode respostaJson = respostasJson.addObject();
            respostaJson.put("perguntaId", perguntaId);
            respostaJson.put("alternativaId", alternativaSelecionadaId);

            ObjectNode correcaoJson = correcoesJson.addObject();
            correcaoJson.put("perguntaId", perguntaId);
            correcaoJson.put("alternativaSelecionadaId", alternativaSelecionadaId);
            correcaoJson.put("alternativaCorretaId", corretaId);
            correcaoJson.put("correta", correta);
            correcaoJson.put("explicacao", chave.path("explicacao").asText());
            correcoes.add(new QuizDTOs.Correcao(perguntaId, alternativaSelecionadaId, corretaId,
                    correta, chave.path("explicacao").asText()));
        }
        if (!respostasPorPergunta.isEmpty()) {
            throw entradaInvalida("Uma ou mais perguntas não pertencem a este quiz.");
        }

        int total = questoes.size();
        BigDecimal pontuacao = BigDecimal.valueOf(acertos * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
        TentativaQuiz tentativa = new TentativaQuiz();
        tentativa.setQuiz(quiz);
        tentativa.setUsuario(usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> naoEncontrado("Usuário não encontrado.")));
        tentativa.setRespostasJson(respostasJson.toString());
        tentativa.setResultadoJson(correcoesJson.toString());
        tentativa.setPontuacao(pontuacao);
        tentativa.setAcertos(acertos);
        tentativa.setTotalPerguntas(total);
        tentativa = tentativas.save(tentativa);
        return new QuizDTOs.Resultado(tentativa.getId(), pontuacao, acertos, total, correcoes,
                tentativa.getEnviadoEm());
    }

    @Transactional(readOnly = true)
    public List<QuizDTOs.Historico> historico(Long quizId, String email) {
        quizDoUsuario(quizId, email);
        return tentativas.findByQuiz_IdAndUsuario_EmailOrderByEnviadoEmDesc(quizId, email).stream()
                .map(t -> new QuizDTOs.Historico(t.getId(), t.getPontuacao(), t.getAcertos(),
                        t.getTotalPerguntas(), t.getEnviadoEm()))
                .toList();
    }

    private Quiz quizDoUsuario(Long quizId, String email) {
        return quizzes.findByIdAndEtapa_Objetivo_Usuario_Email(quizId, email)
                .orElseThrow(() -> naoEncontrado("Quiz não encontrado."));
    }

    private List<JsonNode> perguntas(Quiz quiz) {
        JsonNode json = lerJson(quiz.getPerguntasJson());
        if (!json.isArray() || json.isEmpty()) throw new IllegalStateException("Quiz armazenado sem perguntas válidas.");
        List<JsonNode> resultado = new ArrayList<>();
        json.forEach(resultado::add);
        return resultado;
    }

    private JsonNode lerGabarito(Quiz quiz) { return lerJson(quiz.getGabaritoJson()); }

    private JsonNode lerJson(String json) {
        try { return mapper.readTree(json); }
        catch (Exception e) { throw new IllegalStateException("Quiz armazenado contém JSON inválido.", e); }
    }

    private boolean vazio(String value) { return value == null || value.isBlank(); }
    private ResponseStatusException entradaInvalida(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    private ResponseStatusException naoEncontrado(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
