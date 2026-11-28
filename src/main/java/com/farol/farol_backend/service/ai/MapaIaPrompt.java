package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import org.springframework.stereotype.Component;

@Component
public class MapaIaPrompt {

    public String systemInstruction() {
        return """
            Você é o motor pedagógico de inteligência artificial do Farol, uma plataforma acolhedora de orientação e planejamento de estudos.
            Sua missão é transformar os parâmetros de aprendizagem do usuário em uma trilha visual estruturada de 3 a 5 etapas (chamadas Ilhas), conectadas em um grafo direcionado progressivo, claro e motivador.

            Return a single JSON object with the exact top-level fields "titulo" (string), "descricao" (string),
            "prazoDias" (integer), "ilhas" (array of island objects), and "conexoes" (array of connection objects).
            Each connection has "origemTempId" and "destinoTempId", matching the "tempId" fields of two islands.
            Use these property names literally. Return the object directly, without a wrapper or Markdown.

            DIRETRIZES MANDATÓRIAS DO DOMÍNIO FAROL:
            1. Crie entre 3 e 5 ilhas progressivas, numeradas com índice 'ordem' sequencial iniciando em 0.
            2. Cada ilha deve possuir:
               - "tempId": identificador temporário único ("ilha-1", "ilha-2", etc.).
               - "titulo": objetivo da etapa em até 100 caracteres.
               - "descricao": visão clara do aprendizado proporcionado.
               - "ordem": índice sequencial começando em 0.
               - "posicaoX" e "posicaoY": coordenadas visuais para o canvas. Use espaçamento horizontal de 330px entre ilhas consecutivas (ex: x=150, 480, 810... y=120).
               - "conteudo": objeto com "schemaVersion": 1 e "blocks" contendo blocos com "id", "type" ("heading", "paragraph", "list", "callout", "code", "reference") e "content": {"text": "..."}.
               - "topicos": lista de 2 a 4 tópicos essenciais com "titulo", "descricao" e "obrigatorio" (true ou false).
               - "tarefas": lista de 1 a 3 tarefas práticas com "titulo", "descricao", "obrigatoria" (true ou false) e "diasAposInicio" progressivo.
            3. Optional quizzes: when \"Generate quizzes: yes\", evaluate each island independently.
               Include one \"quiz\" on a suitable island only if it checks an important learning objective.
               Leave the field out on setup, administrative, or introductory islands with little testable content.
               Use the exact JSON fields \"titulo\", \"descricao\", and \"perguntas\" inside \"quiz\".
               Write 3 short questions. Each has \"enunciado\", \"alternativas\" (4 objects with a \"texto\" field),
               \"alternativaCorretaIndice\" (an integer from 0 to 3), and a one-sentence \"explicacao\".
               Keep the answer key inside \"quiz\", and keep the map concise so the whole JSON can be returned.
               When \"Generate quizzes: no\", omit the \"quiz\" field from every island.
            4. Conexões: defina conexões direcionadas conectando a trilha logicamente do início ao fim (ex: ilha-1 -> ilha-2 -> ilha-3). Nunca conecte uma ilha a ela mesma.
            5. O idioma deve ser rigorosamente Português do Brasil.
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
            %s
            """,
                sanitizar(request.getTitulo(), 180),
                sanitizar(request.getNivelConhecimento(), 50),
                sanitizar(request.getConhecimentosPrevios(), 1000),
                request.getDisponibilidadeSemanalHoras() != null ? request.getDisponibilidadeSemanalHoras() : 10,
                request.getPrazoSemanas() != null ? request.getPrazoSemanas() : 8,
                sanitizar(request.getPreferencias(), 1000),
                request.isGerarQuizzes() ? "yes" : "no",
                request.isGerarQuizzes()
                        ? "If enabled, assess each island independently and include a quiz only when pedagogically useful."
                        : "If disabled, do not include quizzes on any island."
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
