package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.ModeloIaRepository;
import com.farol.farol_backend.repository.ProvedorIaRepository;
import com.farol.farol_backend.repository.SolicitacaoIaRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
public class CotaIaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CotaIaService.class);

    public static final ZoneId TIMEZONE_SP = ZoneId.of("America/Sao_Paulo");
    public static final int TOKENS_RESERVA_ESTIMADA = 5000;

    private final PlanoLimiteService planoLimiteService;
    private final UsuarioRepository usuarioRepository;
    private final SolicitacaoIaRepository solicitacaoIaRepository;
    private final ModeloIaRepository modeloIaRepository;
    private final ProvedorIaRepository provedorIaRepository;

    public CotaIaService(
            PlanoLimiteService planoLimiteService,
            UsuarioRepository usuarioRepository,
            SolicitacaoIaRepository solicitacaoIaRepository,
            ModeloIaRepository modeloIaRepository,
            ProvedorIaRepository provedorIaRepository
    ) {
        this.planoLimiteService = planoLimiteService;
        this.usuarioRepository = usuarioRepository;
        this.solicitacaoIaRepository = solicitacaoIaRepository;
        this.modeloIaRepository = modeloIaRepository;
        this.provedorIaRepository = provedorIaRepository;
    }

    /**
     * Valida limites e cria uma reserva atômica de cota (status PROCESSANDO com reserva estimada de 5.000 tokens)
     * sob lock pessimista no usuário, comitando imediatamente para não reter locks durante a chamada externa à IA.
     */
    @Transactional
    public SolicitacaoIa reservarCotaIa(String email, GerarMapaIaRequestDTO request, String nomeModelo, String nomeProvedor) {
        // Bloqueio pessimista do usuário para garantir isolamento contra requisições concorrentes
        Usuario usuario = usuarioRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));

        if (!usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Confirme seu e-mail antes de gerar mapas de estudo com inteligência artificial.");
        }

        // Validação antecipada do limite de mapas ativos
        planoLimiteService.validarLimiteParaCriacao(usuario);

        // Identificação do plano ativo e limites cadastrados no banco
        PlanoLimiteService.InfoPlano plano = planoLimiteService.obterInfoPlano(usuario);
        int limiteSolicitacoes = plano.maxSolicitacoesIaMes();
        long limiteTokens = plano.maxTokensIaMes();

        // Cálculo do período mensal civil com base no fuso America/Sao_Paulo
        ZonedDateTime agoraSp = ZonedDateTime.now(TIMEZONE_SP);
        LocalDateTime inicioMes = agoraSp.with(TemporalAdjusters.firstDayOfMonth())
                .truncatedTo(ChronoUnit.DAYS).toLocalDateTime();
        LocalDateTime inicioProximoMes = agoraSp.with(TemporalAdjusters.firstDayOfMonth())
                .plusMonths(1).truncatedTo(ChronoUnit.DAYS).toLocalDateTime();

        // Contabilização de solicitações ativas (PROCESSANDO contam como reserva, CONCLUIDA como consumo efetivo)
        long solicitacoesUsadas = solicitacaoIaRepository.countSolicitacoesNoPeriodo(
                usuario.getId(),
                List.of(StatusSolicitacaoIa.PROCESSANDO, StatusSolicitacaoIa.CONCLUIDA),
                inicioMes,
                inicioProximoMes
        );

        if (solicitacoesUsadas >= limiteSolicitacoes) {
            LOGGER.warn("Usuário ID {} atingiu o limite mensal de gerações de IA ({}/{} no plano {})",
                    usuario.getId(), solicitacoesUsadas, limiteSolicitacoes, plano.nomePlano());
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    String.format("Você atingiu o limite mensal de %d gerações de mapa por inteligência artificial do seu plano %s. Sua cota será renovada no próximo ciclo.",
                            limiteSolicitacoes, plano.nomePlano())
            );
        }

        // Contabilização de tokens (inclui tokens reais das concluídas + reserva estimada das em processamento)
        long tokensUsados = solicitacaoIaRepository.sumTokensNoPeriodo(
                usuario.getId(),
                List.of(StatusSolicitacaoIa.PROCESSANDO, StatusSolicitacaoIa.CONCLUIDA),
                inicioMes,
                inicioProximoMes
        );

        if (tokensUsados + TOKENS_RESERVA_ESTIMADA > limiteTokens) {
            LOGGER.warn("Usuário ID {} atingiu o limite mensal de tokens de IA ({}/{} no plano {})",
                    usuario.getId(), tokensUsados, limiteTokens, plano.nomePlano());
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    String.format("Você atingiu o limite mensal de tokens de inteligência artificial do seu plano %s. Sua cota será renovada no próximo ciclo.",
                            plano.nomePlano())
            );
        }

        // Obtenção ou registro resiliente de Provedor e Modelo
        ModeloIa modelo = obterOuCriarModelo(nomeProvedor, nomeModelo);

        // Registro da solicitação com reserva de cota
        SolicitacaoIa solicitacao = new SolicitacaoIa();
        solicitacao.setUsuario(usuario);
        solicitacao.setModelo(modelo);
        solicitacao.setTipoOperacao("GERACAO_MAPA");
        solicitacao.setStatus(StatusSolicitacaoIa.PROCESSANDO);
        solicitacao.setEntrada(formatarEntrada(request));
        solicitacao.setTokensEntrada(0);
        solicitacao.setTokensSaida(TOKENS_RESERVA_ESTIMADA);
        solicitacao.setSolicitadaEm(agoraSp.toLocalDateTime());

        SolicitacaoIa salva = solicitacaoIaRepository.save(solicitacao);
        LOGGER.info("Reserva de cota de IA realizada com sucesso para usuário {} (Solicitação ID: {}, Plano: {})",
                usuario.getEmail(), salva.getId(), plano.nomePlano());
        return salva;
    }

    /**
     * Atualiza a solicitação para FALHOU, liberando a reserva de cota de gerações e tokens,
     * preservando integralmente o registro para histórico e auditoria.
     */
    @Transactional
    public void registrarFalha(Long solicitacaoId, String motivo) {
        if (solicitacaoId == null) {
            return;
        }
        solicitacaoIaRepository.findById(solicitacaoId).ifPresent(s -> {
            s.setStatus(StatusSolicitacaoIa.FALHOU);
            s.setTokensEntrada(0);
            s.setTokensSaida(0);
            s.setConcluidaEm(LocalDateTime.now(TIMEZONE_SP));
            String erroTruncado = (motivo != null && motivo.length() > 2000) ? motivo.substring(0, 2000) : motivo;
            s.setResposta(erroTruncado != null ? "FALHA: " + erroTruncado : "FALHA");
            solicitacaoIaRepository.save(s);
            LOGGER.warn("Solicitação de IA ID {} marcada como FALHOU. Reserva de cota liberada. Motivo: {}",
                    solicitacaoId, erroTruncado);
        });
    }

    /**
     * Conclui a solicitação com sucesso, consolidando os tokens reais de entrada e saída.
     */
    @Transactional
    public void concluirSolicitacao(Long solicitacaoId, int tokensEntrada, int tokensSaida, String respostaJson) {
        if (solicitacaoId == null) {
            return;
        }
        solicitacaoIaRepository.findById(solicitacaoId).ifPresent(s -> {
            s.setStatus(StatusSolicitacaoIa.CONCLUIDA);
            s.setTokensEntrada(tokensEntrada);
            s.setTokensSaida(tokensSaida);
            s.setConcluidaEm(LocalDateTime.now(TIMEZONE_SP));
            if (respostaJson != null) {
                s.setResposta(respostaJson);
            }
            solicitacaoIaRepository.save(s);
            LOGGER.info("Solicitação de IA ID {} CONCLUÍDA com sucesso. Consumo real: {} tokens (entrada: {}, saída: {})",
                    solicitacaoId, (tokensEntrada + tokensSaida), tokensEntrada, tokensSaida);
        });
    }

    private ModeloIa obterOuCriarModelo(String nomeProvedor, String nomeModelo) {
        String provedorNome = (nomeProvedor != null && !nomeProvedor.isBlank()) ? nomeProvedor.trim() : "Google";
        String modeloNome = (nomeModelo != null && !nomeModelo.isBlank()) ? nomeModelo.trim() : "gemini-3.8-flash";

        return modeloIaRepository.findByNomeModeloIgnoreCase(modeloNome)
                .orElseGet(() -> {
                    ProvedorIa provedor = provedorIaRepository.findByNomeIgnoreCase(provedorNome)
                            .orElseGet(() -> provedorIaRepository.save(new ProvedorIa(provedorNome)));
                    return modeloIaRepository.save(new ModeloIa(provedor, modeloNome));
                });
    }

    private String formatarEntrada(GerarMapaIaRequestDTO request) {
        if (request == null) {
            return "Sem parâmetros";
        }
        return String.format("Objetivo: %s | Nível: %s | Prazo: %s semanas | Horas: %s/sem",
                request.getTitulo(),
                request.getNivelConhecimento(),
                request.getPrazoSemanas(),
                request.getDisponibilidadeSemanalHoras());
    }
}
