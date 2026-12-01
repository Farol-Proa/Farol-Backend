package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapaIaPromptTest {
    private final MapaIaPrompt prompt = new MapaIaPrompt();

    @Test
    void instrucoesPedagogicasLimitamQuizzesAIlhasPertinentes() {
        String system = prompt.systemInstruction();

        assertTrue(system.contains("checks an important learning objective"));
        assertTrue(system.contains("Write three short questions per quiz"));
        assertTrue(system.contains("When quizzes are disabled, omit them entirely"));
        assertFalse(system.contains("\"alternativaCorretaIndice\""));
    }

    @Test
    void conteudoDoUsuarioRespeitaFlagDeQuizEDefaultDesativado() {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Java", null, null, null, null, null);
        assertFalse(request.isGerarQuizzes());
        String withoutQuiz = prompt.userContent(request);
        assertTrue(withoutQuiz.lines().anyMatch(line -> line.strip().equals("- Generate quizzes: no")));

        request.setGerarQuizzes(true);
        String withQuiz = prompt.userContent(request);
        assertTrue(withQuiz.lines().anyMatch(line -> line.strip().equals("- Generate quizzes: yes")));
    }
}
