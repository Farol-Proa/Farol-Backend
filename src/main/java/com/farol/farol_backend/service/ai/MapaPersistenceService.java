package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.MapaArvoreDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.service.MapaArvoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Service
public class MapaPersistenceService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MapaPersistenceService.class);

    private final UsuarioRepository usuarioRepository;
    private final ObjetivoRepository objetivoRepository;
    private final EtapaRepository etapaRepository;
    private final ConexaoEtapasRepository conexaoEtapasRepository;
    private final TopicoRepository topicoRepository;
    private final TarefaRepository tarefaRepository;
    private final PlanoLimiteService planoLimiteService;
    private final MapaArvoreService mapaArvoreService;
    private final CotaIaService cotaIaService;
    private final QuizRepository quizRepository;
    private final ObjectMapper objectMapper;

    public MapaPersistenceService(
            UsuarioRepository usuarioRepository,
            ObjetivoRepository objetivoRepository,
            EtapaRepository etapaRepository,
            ConexaoEtapasRepository conexaoEtapasRepository,
            TopicoRepository topicoRepository,
            TarefaRepository tarefaRepository,
            PlanoLimiteService planoLimiteService,
            MapaArvoreService mapaArvoreService
    ) {
        this(usuarioRepository, objetivoRepository, etapaRepository, conexaoEtapasRepository,
                topicoRepository, tarefaRepository, planoLimiteService, mapaArvoreService, null,
                null, new ObjectMapper());
    }

    public MapaPersistenceService(
            UsuarioRepository usuarioRepository,
            ObjetivoRepository objetivoRepository,
            EtapaRepository etapaRepository,
            ConexaoEtapasRepository conexaoEtapasRepository,
            TopicoRepository topicoRepository,
            TarefaRepository tarefaRepository,
            PlanoLimiteService planoLimiteService,
            MapaArvoreService mapaArvoreService,
            CotaIaService cotaIaService
    ) {
        this(usuarioRepository, objetivoRepository, etapaRepository, conexaoEtapasRepository,
                topicoRepository, tarefaRepository, planoLimiteService, mapaArvoreService,
                cotaIaService, null, new ObjectMapper());
    }

    @Autowired
    public MapaPersistenceService(
            UsuarioRepository usuarioRepository,
            ObjetivoRepository objetivoRepository,
            EtapaRepository etapaRepository,
            ConexaoEtapasRepository conexaoEtapasRepository,
            TopicoRepository topicoRepository,
            TarefaRepository tarefaRepository,
            PlanoLimiteService planoLimiteService,
            MapaArvoreService mapaArvoreService,
            CotaIaService cotaIaService,
            QuizRepository quizRepository,
            ObjectMapper objectMapper
    ) {
        this.usuarioRepository = usuarioRepository;
        this.objetivoRepository = objetivoRepository;
        this.etapaRepository = etapaRepository;
        this.conexaoEtapasRepository = conexaoEtapasRepository;
        this.topicoRepository = topicoRepository;
        this.tarefaRepository = tarefaRepository;
        this.planoLimiteService = planoLimiteService;
        this.mapaArvoreService = mapaArvoreService;
        this.cotaIaService = cotaIaService;
        this.quizRepository = quizRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public MapaArvoreDTO persistirMapaGerado(MapaIaResponseDTO sanitizado, String email) {
        return persistirMapaGerado(sanitizado, email, null, 0, 0, null);
    }

    @Transactional
    public MapaArvoreDTO persistirMapaGerado(
            MapaIaResponseDTO sanitizado,
            String email,
            Long solicitacaoId,
            int tokensEntrada,
            int tokensSaida,
            String respostaJson
    ) {
        // Bloqueio pessimista por linha do usuário para evitar concorrência no limite de mapas
        Usuario usuario = usuarioRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));

        if (!usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Confirme seu e-mail antes de gerar mapas de estudo com inteligência artificial.");
        }

        // Validação compartilhada de limites sob bloqueio pessimista
        planoLimiteService.validarLimiteParaCriacao(usuario);

        // 1. Persistir Objetivo
        Objetivo objetivo = new Objetivo();
        objetivo.setUsuario(usuario);
        objetivo.setTitulo(sanitizado.titulo());
        objetivo.setDescricao(sanitizado.descricao());
        objetivo.setStatus(StatusObjetivo.NAO_INICIADO);
        objetivo.setPrioridade(PrioridadeObjetivo.MEDIA);
        objetivo.setOrigemCriacao(OrigemCriacao.IA);

        int prazoDias = (sanitizado.prazoDias() != null && sanitizado.prazoDias() > 0) ? sanitizado.prazoDias() : 60;
        objetivo.setPrazo(LocalDate.now().plusDays(prazoDias));
        objetivo = objetivoRepository.save(objetivo);

        // 2. Persistir Etapas, Tópicos e Tarefas
        Map<String, Etapa> etapaPorTempId = new HashMap<>();

        for (MapaIaResponseDTO.IlhaIaDTO ilhaIa : sanitizado.ilhas()) {
            Etapa etapa = new Etapa();
            etapa.setObjetivo(objetivo);
            etapa.setTitulo(ilhaIa.titulo());
            etapa.setDescricao(ilhaIa.descricao());
            etapa.setOrdem(ilhaIa.ordem() != null ? ilhaIa.ordem() : 0);
            etapa.setStatus(StatusEtapa.NAO_INICIADA);
            etapa.setPosicaoX(ilhaIa.posicaoX() != null ? ilhaIa.posicaoX() : 0.0);
            etapa.setPosicaoY(ilhaIa.posicaoY() != null ? ilhaIa.posicaoY() : 0.0);
            etapa.setConteudo(ilhaIa.conteudo() != null ? ilhaIa.conteudo().toString() : null);
            etapa = etapaRepository.save(etapa);

            etapaPorTempId.put(ilhaIa.tempId(), etapa);

            if (ilhaIa.quiz() != null) {
                if (quizRepository == null) {
                    throw new IllegalStateException("Repositório de quizzes não configurado.");
                }
                quizRepository.save(criarQuiz(etapa, ilhaIa.quiz()));
            }

            // Persistir Tópicos
            if (ilhaIa.topicos() != null) {
                int ordemTopico = 0;
                for (MapaIaResponseDTO.TopicoIaDTO topicoIa : ilhaIa.topicos()) {
                    Topico topico = new Topico(
                            etapa,
                            UUID.randomUUID().toString(),
                            topicoIa.titulo(),
                            topicoIa.descricao(),
                            topicoIa.obrigatorio() != null ? topicoIa.obrigatorio() : true,
                            ordemTopico++
                    );
                    topicoRepository.save(topico);
                }
            }

            // Persistir Tarefas
            if (ilhaIa.tarefas() != null) {
                int ordemTarefa = 0;
                for (MapaIaResponseDTO.TarefaIaDTO tarefaIa : ilhaIa.tarefas()) {
                    Tarefa tarefa = new Tarefa();
                    tarefa.setEtapa(etapa);
                    tarefa.setTitulo(tarefaIa.titulo());
                    tarefa.setDescricao(tarefaIa.descricao());
                    tarefa.setObrigatoria(tarefaIa.obrigatoria() != null ? tarefaIa.obrigatoria() : true);
                    tarefa.setConcluida(false);
                    tarefa.setOrigemCriacao(OrigemCriacao.IA);
                    tarefa.setOrdem(ordemTarefa++);

                    int dias = (tarefaIa.diasAposInicio() != null && tarefaIa.diasAposInicio() >= 0)
                            ? tarefaIa.diasAposInicio()
                            : (etapa.getOrdem() * 7 + 3);
                    tarefa.setPrazo(LocalDate.now().plusDays(dias).atTime(23, 59, 59));

                    tarefaRepository.save(tarefa);
                }
            }
        }

        // Escolhe a ligação inicial uma vez, durante a geração.
        var ilhas = etapaPorTempId.values();
        var ultima = ilhas.stream().max(Comparator.comparing(Etapa::getOrdem).thenComparing(Etapa::getId));
        if (ultima.isPresent()) {
            double ultimoX = ilhas.stream().mapToDouble(Etapa::getPosicaoX).max().orElse(0);
            objetivo.posicionarDestinoFinal(ultimoX + 344, ultima.get().getPosicaoY());
            objetivo.setDestinoFinalEtapaId(ultima.get().getId());
        }

        // 3. Persistir Conexões entre Etapas
        if (sanitizado.conexoes() != null) {
            for (MapaIaResponseDTO.ConexaoIaDTO conexaoIa : sanitizado.conexoes()) {
                Etapa origem = etapaPorTempId.get(conexaoIa.origemTempId());
                Etapa destino = etapaPorTempId.get(conexaoIa.destinoTempId());

                if (origem != null && destino != null && !origem.getId().equals(destino.getId())) {
                    ConexaoEtapas conexao = new ConexaoEtapas(objetivo, origem, destino);
                    conexaoEtapasRepository.save(conexao);
                }
            }
        }

        // 4. Concluir a solicitação de IA consolidando os tokens reais consumidos
        if (cotaIaService != null && solicitacaoId != null) {
            cotaIaService.concluirSolicitacao(solicitacaoId, tokensEntrada, tokensSaida, respostaJson);
        }

        LOGGER.info("Mapa de estudos ID {} gerado e persistido com sucesso.", objetivo.getId());
        return mapaArvoreService.buscar(objetivo.getId(), email);
    }

    private Quiz criarQuiz(Etapa etapa, MapaIaResponseDTO.QuizIaDTO quizIa) {
        ArrayNode perguntasPublicas = objectMapper.createArrayNode();
        ObjectNode gabarito = objectMapper.createObjectNode();
        for (MapaIaResponseDTO.PerguntaIaDTO perguntaIa : quizIa.perguntas()) {
            String perguntaId = UUID.randomUUID().toString();
            ArrayNode alternativasPublicas = objectMapper.createArrayNode();
            String alternativaCorretaId = null;
            for (int i = 0; i < perguntaIa.alternativas().size(); i++) {
                MapaIaResponseDTO.AlternativaIaDTO alternativaIa = perguntaIa.alternativas().get(i);
                String alternativaId = UUID.randomUUID().toString();
                ObjectNode alternativa = alternativasPublicas.addObject();
                alternativa.put("id", alternativaId);
                alternativa.put("texto", alternativaIa.texto());
                if (i == perguntaIa.alternativaCorretaIndice()) alternativaCorretaId = alternativaId;
            }
            ObjectNode pergunta = perguntasPublicas.addObject();
            pergunta.put("id", perguntaId);
            pergunta.put("enunciado", perguntaIa.enunciado());
            pergunta.set("alternativas", alternativasPublicas);

            ObjectNode chave = gabarito.putObject(perguntaId);
            chave.put("alternativaCorretaId", alternativaCorretaId);
            chave.put("explicacao", perguntaIa.explicacao());
        }

        Quiz quiz = new Quiz();
        quiz.setEtapa(etapa);
        quiz.setTitulo(quizIa.titulo());
        quiz.setDescricao(quizIa.descricao());
        quiz.setPerguntasJson(perguntasPublicas.toString());
        quiz.setGabaritoJson(gabarito.toString());
        return quiz;
    }
}
