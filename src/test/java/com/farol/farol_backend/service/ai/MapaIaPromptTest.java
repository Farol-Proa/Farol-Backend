package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapaIaPromptTest {
    private final MapaIaPrompt prompt = new MapaIaPrompt();

    @Test
    void instrucoesDefinemFormatoCompartilhadoEQuizOpcional() {
        String system = prompt.systemInstruction();

        assertTrue(system.contains("exact top-level fields \"titulo\""));
        assertTrue(system.contains("\"alternativaCorretaIndice\""));
        assertTrue(system.contains("When \"Generate quizzes: no\", omit the \"quiz\" field"));
    }

    @Test
    void conteudoDoUsuarioRespeitaFlagDeQuizEDefaultDesativado() {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Java", null, null, null, null, null);
        assertFalse(request.isGerarQuizzes());
        String withoutQuiz = prompt.userContent(request);
        assertTrue(withoutQuiz.contains("Generate quizzes: no"));
        assertTrue(withoutQuiz.contains("If disabled, do not include quizzes on any island."));

        request.setGerarQuizzes(true);
        String withQuiz = prompt.userContent(request);
        assertTrue(withQuiz.contains("Generate quizzes: yes"));
        assertTrue(withQuiz.contains("assess each island independently"));
    }
}
