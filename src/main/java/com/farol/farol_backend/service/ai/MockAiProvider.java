package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

@Component
public class MockAiProvider implements AiProvider {

    private final ObjectMapper objectMapper;

    public MockAiProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String getNome() {
        return "MOCK";
    }

    @Override
    public boolean estaDisponivel() {
        return true;
    }

    @Override
    public MapaIaResponseDTO gerarMapa(GerarMapaIaRequestDTO request) {
        return gerarMapaCompleto(request).mapa();
    }

    @Override
    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request) {
        String tema = (request != null && request.getTitulo() != null && !request.getTitulo().isBlank())
                ? request.getTitulo().trim()
                : "Plano de Estudos";

        String nivel = (request != null && request.getNivelConhecimento() != null)
                ? request.getNivelConhecimento()
                : "Iniciante";

        int prazoDias = (request != null && request.getPrazoSemanas() != null && request.getPrazoSemanas() > 0)
                ? request.getPrazoSemanas() * 7
                : 45;

        // Ilha 1
        ObjectNode c1 = objectMapper.createObjectNode();
        c1.put("schemaVersion", 1);
        ArrayNode b1 = c1.putArray("blocks");
        b1.addObject().put("id", "blk-m1").put("type", "heading").putObject("content").put("text", "Fundamentos de " + tema);
        b1.addObject().put("id", "blk-m2").put("type", "paragraph").putObject("content")
                .put("text", "Primeiros passos estruturados para dominar a base essencial de " + tema + " no nível " + nivel + ".");

        MapaIaResponseDTO.IlhaIaDTO ilha1 = new MapaIaResponseDTO.IlhaIaDTO(
                "ilha-1",
                "Fundamentos: " + tema,
                "Compreensão dos conceitos fundamentais e preparação do ambiente.",
                0,
                150.0,
                120.0,
                c1,
                List.of(
                        new MapaIaResponseDTO.TopicoIaDTO("Visão Geral e Conceitos Básicos", "Introdução teórica estruturada", true),
                        new MapaIaResponseDTO.TopicoIaDTO("Configuração do Ambiente de Estudos", "Ferramentas essenciais para iniciar", true),
                        new MapaIaResponseDTO.TopicoIaDTO("Primeiros Exemplos Práticos", "Exercícios básicos iniciais", false)
                ),
                List.of(
                        new MapaIaResponseDTO.TarefaIaDTO("Instalar ferramentas e configurar ambiente", "Deixar o espaço de trabalho pronto", true, 2),
                        new MapaIaResponseDTO.TarefaIaDTO("Completar os exercícios introdutórios", "Praticar conceitos fundamentais", true, 5)
                )
        );

        // Ilha 2
        ObjectNode c2 = objectMapper.createObjectNode();
        c2.put("schemaVersion", 1);
        ArrayNode b2 = c2.putArray("blocks");
        b2.addObject().put("id", "blk-m3").put("type", "heading").putObject("content").put("text", "Aprofundamento e Prática");
        b2.addObject().put("id", "blk-m4").put("type", "paragraph").putObject("content")
                .put("text", "Nesta etapa você aprofunda as técnicas e metodologias centrais para ganhar autonomia em " + tema + ".");

        MapaIaResponseDTO.IlhaIaDTO ilha2 = new MapaIaResponseDTO.IlhaIaDTO(
                "ilha-2",
                "Desenvolvimento Prático",
                "Aplicação prática e aprofundamento das técnicas centrais.",
                1,
                480.0,
                120.0,
                c2,
                List.of(
                        new MapaIaResponseDTO.TopicoIaDTO("Técnicas e Metodologias Centrais", "Estruturas avançadas do domínio", true),
                        new MapaIaResponseDTO.TopicoIaDTO("Resolução de Problemas Reais", "Estudos de caso aplicados", true)
                ),
                List.of(
                        new MapaIaResponseDTO.TarefaIaDTO("Desenvolver o primeiro mini-projeto guiado", "Construir uma solução completa do início ao fim", true, 12),
                        new MapaIaResponseDTO.TarefaIaDTO("Revisar e refatorar código/atividades", "Aprimorar qualidade e boas práticas", false, 16)
                )
        );

        // Ilha 3
        ObjectNode c3 = objectMapper.createObjectNode();
        c3.put("schemaVersion", 1);
        ArrayNode b3 = c3.putArray("blocks");
        b3.addObject().put("id", "blk-m5").put("type", "heading").putObject("content").put("text", "Consolidação e Projeto Final");
        b3.addObject().put("id", "blk-m6").put("type", "paragraph").putObject("content")
                .put("text", "Integração de todo o aprendizado em um projeto final para consolidar seu conhecimento.");

        MapaIaResponseDTO.IlhaIaDTO ilha3 = new MapaIaResponseDTO.IlhaIaDTO(
                "ilha-3",
                "Consolidação e Projeto",
                "Construção de projeto de portfólio e próximos passos autônomos.",
                2,
                810.0,
                120.0,
                c3,
                List.of(
                        new MapaIaResponseDTO.TopicoIaDTO("Projeto Prático Integrador", "Construção de uma solução autônoma", true),
                        new MapaIaResponseDTO.TopicoIaDTO("Autoavaliação e Próximos Desafios", "Revisão geral do caminho percorrido", false)
                ),
                List.of(
                        new MapaIaResponseDTO.TarefaIaDTO("Finalizar projeto integrador de " + tema, "Publicar e registrar resultados alcançados", true, 28)
                )
        );

        MapaIaResponseDTO mapa = new MapaIaResponseDTO(
                "Trilha: " + tema,
                "Plano de estudos estruturado gerado para apoiar seu objetivo em " + tema + ".",
                prazoDias,
                List.of(ilha1, ilha2, ilha3),
                List.of(
                        new MapaIaResponseDTO.ConexaoIaDTO("ilha-1", "ilha-2"),
                        new MapaIaResponseDTO.ConexaoIaDTO("ilha-2", "ilha-3")
                )
        );

        int promptTokens = Math.max(150, tema.length() * 5);
        int completionTokens = 850;

        return new RespostaIaCompletaDTO(mapa, promptTokens, completionTokens, "mock-pedagogico", "Mock", null);
    }
}
