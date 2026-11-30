package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.springframework.stereotype.Component;

@Component
public class MapaIaPrompt {

    public String systemInstruction() {
        return """
            You design practical study roadmaps for Farol. Write all learner-facing content in Brazilian Portuguese.
            Build a connected sequence of 3 to 5 islands, from prerequisites to a task that demonstrates the learner's goal.
            Match the depth to the learner's level, available hours, and deadline. Give each island a short, concrete title,
            a concise explanation and useful study material. Prefer actionable guidance to generic encouragement.
            Include 2 to 4 topics and 1 to 3 tasks per island. Mark essential work as required and suggest realistic,
            progressive task deadlines. Order the islands from zero and space them about 330 pixels apart horizontally.
            Connect neighboring learning steps using their temporary IDs. Never connect an island to itself.
            Use text for headings, paragraphs and callouts, items for lists, and code for code examples.
            Include references only when you know a credible HTTP or HTTPS URL.
            When quizzes are enabled, add one only where it checks an important learning objective.
            Write three short questions per quiz, each with one correct answer, three plausible distractors
            and a one-sentence explanation. Omit the quiz or use null for an island that does not need one.
            When quizzes are disabled, omit them entirely. Keep the map concise enough to return in full.
            """;
    }

    public String userContent(GerarMapaIaRequestDTO request) {
        return String.format("""
            Parâmetros do usuário para elaboração da rota de estudo:
            - Objetivo de aprendizagem: %s
            - Nível de conhecimento: %s
            - Conhecimentos prévios: %s
            - Disponibilidade semanal: %s horas por semana
            - Prazo estimado: %s semanas
            - Preferências e metodologia: %s
            - Generate quizzes: %s
            """,
                sanitizar(request.getTitulo(), 180),
                sanitizar(request.getNivelConhecimento(), 50),
                sanitizar(request.getConhecimentosPrevios(), 1000),
                request.getDisponibilidadeSemanalHoras() != null ? request.getDisponibilidadeSemanalHoras() : 10,
                request.getPrazoSemanas() != null ? request.getPrazoSemanas() : 8,
                sanitizar(request.getPreferencias(), 1000),
                request.isGerarQuizzes() ? "yes" : "no"
        );
    }

    private String sanitizar(String texto, int maxChars) {
        if (texto == null) {
            return "";
        }
        // Remove caracteres de controle não imprimíveis, mantendo quebras de linha e tabs comuns.
        String limpo = texto.replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "").trim();
        if (limpo.length() > maxChars) {
            limpo = limpo.substring(0, maxChars);
        }
        return limpo;
    }
}
