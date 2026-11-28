package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.*;

@Component
public class AiResponseValidator {

    private final ObjectMapper objectMapper;

    public AiResponseValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public MapaIaResponseDTO validarESanitizar(MapaIaResponseDTO bruto, String tituloFallback) {
        return validarESanitizar(bruto, tituloFallback, false);
    }

    public MapaIaResponseDTO validarESanitizar(MapaIaResponseDTO bruto, String tituloFallback, boolean gerarQuizzes) {
        if (bruto == null) {
            throw new IllegalArgumentException("A resposta da IA não pode ser nula.");
        }

        String titulo = bruto.titulo();
        if (titulo == null || titulo.isBlank()) {
            titulo = (tituloFallback != null && !tituloFallback.isBlank()) ? tituloFallback.trim() : "Trilha de Estudos";
        }
        if (titulo.length() > 180) {
            titulo = titulo.substring(0, 180).trim();
        }

        String descricao = bruto.descricao();
        if (descricao != null && descricao.length() > 1000) {
            descricao = descricao.substring(0, 1000).trim();
        }

        Integer prazoDias = bruto.prazoDias();
        if (prazoDias == null || prazoDias <= 0) {
            prazoDias = 60;
        }

        List<MapaIaResponseDTO.IlhaIaDTO> ilhasBrutas = bruto.ilhas();
        if (ilhasBrutas == null || ilhasBrutas.isEmpty()) {
            throw new IllegalArgumentException("A resposta da IA deve conter pelo menos duas ilhas de estudo.");
        }

        List<MapaIaResponseDTO.IlhaIaDTO> ilhasSanitizadas = new ArrayList<>();
        Set<String> tempIds = new HashSet<>();

        for (int i = 0; i < ilhasBrutas.size(); i++) {
            MapaIaResponseDTO.IlhaIaDTO ilha = ilhasBrutas.get(i);
            if (ilha == null) continue;

            String tempId = ilha.tempId();
            if (tempId == null || tempId.isBlank() || tempIds.contains(tempId)) {
                tempId = "ilha-" + (i + 1);
            }
            tempIds.add(tempId);

            String tituloIlha = ilha.titulo();
            if (tituloIlha == null || tituloIlha.isBlank()) {
                tituloIlha = "Etapa " + (i + 1);
            }
            if (tituloIlha.length() > 180) {
                tituloIlha = tituloIlha.substring(0, 180).trim();
            }

            String descIlha = ilha.descricao();
            if (descIlha != null && descIlha.length() > 1000) {
                descIlha = descIlha.substring(0, 1000).trim();
            }

            int ordem = (ilha.ordem() != null && ilha.ordem() >= 0) ? ilha.ordem() : i;

            double posX = (ilha.posicaoX() != null && Double.isFinite(ilha.posicaoX()))
                    ? ilha.posicaoX()
                    : 150.0 + (i % 3) * 330.0;
            double posY = (ilha.posicaoY() != null && Double.isFinite(ilha.posicaoY()))
                    ? ilha.posicaoY()
                    : 100.0 + (i / 3) * 270.0;

            JsonNode conteudo = sanitizarConteudo(ilha.conteudo(), tituloIlha, descIlha);
            List<MapaIaResponseDTO.TopicoIaDTO> topicos = sanitizarTopicos(ilha.topicos());
            List<MapaIaResponseDTO.TarefaIaDTO> tarefas = sanitizarTarefas(ilha.tarefas());
            MapaIaResponseDTO.QuizIaDTO quiz = gerarQuizzes ? sanitizarQuiz(ilha.quiz()) : null;

            ilhasSanitizadas.add(new MapaIaResponseDTO.IlhaIaDTO(
                    tempId, tituloIlha, descIlha, ordem, posX, posY, conteudo, topicos, tarefas, quiz
            ));
        }

        if (ilhasSanitizadas.size() < 2) {
            throw new IllegalArgumentException("O mapa gerado pela IA precisa de pelo menos 2 ilhas válidas.");
        }

        List<MapaIaResponseDTO.ConexaoIaDTO> conexoesSanitizadas = sanitizarConexoes(bruto.conexoes(), tempIds, ilhasSanitizadas);

        return new MapaIaResponseDTO(
                titulo,
                descricao,
                prazoDias,
                ilhasSanitizadas,
                conexoesSanitizadas
        );
    }

    private MapaIaResponseDTO.QuizIaDTO sanitizarQuiz(MapaIaResponseDTO.QuizIaDTO quiz) {
        if (quiz == null || quiz.titulo() == null || quiz.titulo().isBlank()
                || quiz.descricao() == null || quiz.descricao().isBlank()
                || quiz.perguntas() == null || quiz.perguntas().size() < 2 || quiz.perguntas().size() > 4) {
            return null;
        }
        List<MapaIaResponseDTO.PerguntaIaDTO> perguntas = new ArrayList<>();
        for (MapaIaResponseDTO.PerguntaIaDTO p : quiz.perguntas()) {
            if (p == null || p.enunciado() == null || p.enunciado().isBlank()
                    || p.alternativas() == null || p.alternativas().size() != 4
                    || p.alternativaCorretaIndice() == null || p.alternativaCorretaIndice() < 0
                    || p.alternativaCorretaIndice() >= 4 || p.explicacao() == null || p.explicacao().isBlank()) {
                return null;
            }
            List<MapaIaResponseDTO.AlternativaIaDTO> alternativas = new ArrayList<>();
            for (MapaIaResponseDTO.AlternativaIaDTO a : p.alternativas()) {
                if (a == null || a.texto() == null || a.texto().isBlank()) return null;
                alternativas.add(new MapaIaResponseDTO.AlternativaIaDTO(truncar(a.texto(), 300)));
            }
            perguntas.add(new MapaIaResponseDTO.PerguntaIaDTO(
                    truncar(p.enunciado(), 500), alternativas, p.alternativaCorretaIndice(), truncar(p.explicacao(), 500)));
        }
        return new MapaIaResponseDTO.QuizIaDTO(truncar(quiz.titulo(), 180), truncar(quiz.descricao(), 500), perguntas);
    }

    private String truncar(String texto, int limite) {
        String limpo = texto.trim();
        return limpo.length() > limite ? limpo.substring(0, limite).trim() : limpo;
    }

    private JsonNode sanitizarConteudo(JsonNode bruto, String tituloIlha, String descIlha) {
        if (bruto != null && bruto.isObject() && bruto.path("schemaVersion").asInt(-1) == 1 && bruto.path("blocks").isArray()) {
            boolean valido = true;
            Set<String> ids = new HashSet<>();
            Set<String> tiposAceitos = Set.of("paragraph", "heading", "list", "callout", "code", "reference");

            for (JsonNode b : bruto.path("blocks")) {
                String id = b.path("id").asText("");
                String type = b.path("type").asText("");
                if (id.isBlank() || !ids.add(id) || !tiposAceitos.contains(type) || !b.path("content").isObject()) {
                    valido = false;
                    break;
                }
                if (type.equals("reference")) {
                    String url = b.path("content").path("url").asText("");
                    if (!url.matches("https?://[^\\s]+")) {
                        valido = false;
                        break;
                    }
                }
            }

            if (valido && ids.size() > 0) {
                return bruto;
            }
        }

        ObjectNode defaultConteudo = objectMapper.createObjectNode();
        defaultConteudo.put("schemaVersion", 1);
        ArrayNode blocks = defaultConteudo.putArray("blocks");

        ObjectNode heading = blocks.addObject();
        heading.put("id", "bloco-h1-" + UUID.randomUUID().toString().substring(0, 8));
        heading.put("type", "heading");
        heading.putObject("content").put("text", tituloIlha);

        ObjectNode paragraph = blocks.addObject();
        paragraph.put("id", "bloco-p1-" + UUID.randomUUID().toString().substring(0, 8));
        paragraph.put("type", "paragraph");
        paragraph.putObject("content").put("text", (descIlha != null && !descIlha.isBlank())
                ? descIlha
                : "Explore os tópicos e materiais desta ilha para desenvolver seus conhecimentos.");

        return defaultConteudo;
    }

    private List<MapaIaResponseDTO.TopicoIaDTO> sanitizarTopicos(List<MapaIaResponseDTO.TopicoIaDTO> topicosBrutos) {
        List<MapaIaResponseDTO.TopicoIaDTO> sanitizados = new ArrayList<>();
        if (topicosBrutos == null) return sanitizados;

        for (MapaIaResponseDTO.TopicoIaDTO t : topicosBrutos) {
            if (t == null) continue;
            String titulo = t.titulo();
            if (titulo == null || titulo.isBlank()) continue;
            if (titulo.length() > 180) titulo = titulo.substring(0, 180).trim();

            String desc = t.descricao();
            if (desc != null && desc.length() > 500) desc = desc.substring(0, 500).trim();

            boolean obrigatorio = (t.obrigatorio() != null) ? t.obrigatorio() : true;

            sanitizados.add(new MapaIaResponseDTO.TopicoIaDTO(titulo, desc, obrigatorio));
        }

        return sanitizados;
    }

    private List<MapaIaResponseDTO.TarefaIaDTO> sanitizarTarefas(List<MapaIaResponseDTO.TarefaIaDTO> tarefasBrutas) {
        List<MapaIaResponseDTO.TarefaIaDTO> sanitizadas = new ArrayList<>();
        if (tarefasBrutas == null) return sanitizadas;

        for (MapaIaResponseDTO.TarefaIaDTO t : tarefasBrutas) {
            if (t == null) continue;
            String titulo = t.titulo();
            if (titulo == null || titulo.isBlank()) continue;
            if (titulo.length() > 180) titulo = titulo.substring(0, 180).trim();

            String desc = t.descricao();
            if (desc != null && desc.length() > 500) desc = desc.substring(0, 500).trim();

            boolean obrigatoria = (t.obrigatoria() != null) ? t.obrigatoria() : true;
            int dias = (t.diasAposInicio() != null && t.diasAposInicio() >= 0) ? t.diasAposInicio() : 3;

            sanitizadas.add(new MapaIaResponseDTO.TarefaIaDTO(titulo, desc, obrigatoria, dias));
        }

        return sanitizadas;
    }

    private List<MapaIaResponseDTO.ConexaoIaDTO> sanitizarConexoes(
            List<MapaIaResponseDTO.ConexaoIaDTO> conexoesBrutas,
            Set<String> tempIdsValidos,
            List<MapaIaResponseDTO.IlhaIaDTO> ilhas
    ) {
        List<MapaIaResponseDTO.ConexaoIaDTO> sanitizadas = new ArrayList<>();
        Set<String> paresVistos = new HashSet<>();

        if (conexoesBrutas != null) {
            for (MapaIaResponseDTO.ConexaoIaDTO c : conexoesBrutas) {
                if (c == null) continue;
                String o = c.origemTempId();
                String d = c.destinoTempId();

                if (o == null || d == null || o.isBlank() || d.isBlank()) continue;
                if (!tempIdsValidos.contains(o) || !tempIdsValidos.contains(d)) continue;
                if (o.equals(d)) continue;

                String[] par = new String[]{o, d};
                Arrays.sort(par);
                String chave = par[0] + ":" + par[1];

                if (paresVistos.add(chave)) {
                    sanitizadas.add(new MapaIaResponseDTO.ConexaoIaDTO(o, d));
                }
            }
        }

        // Se nenhuma conexão válida foi gerada, conectar sequencialmente as ilhas para criar um roadmap visual navegável
        if (sanitizadas.isEmpty() && ilhas.size() > 1) {
            for (int i = 0; i < ilhas.size() - 1; i++) {
                String o = ilhas.get(i).tempId();
                String d = ilhas.get(i + 1).tempId();
                sanitizadas.add(new MapaIaResponseDTO.ConexaoIaDTO(o, d));
            }
        }

        return sanitizadas;
    }
}
