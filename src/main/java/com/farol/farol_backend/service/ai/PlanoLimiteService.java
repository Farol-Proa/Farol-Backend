package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.model.LimitesPlano;
import com.farol.farol_backend.model.Plano;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.PlanoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class PlanoLimiteService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlanoLimiteService.class);

    private final PlanoRepository planoRepository;
    private final ObjetivoRepository objetivoRepository;

    public PlanoLimiteService(PlanoRepository planoRepository, ObjetivoRepository objetivoRepository) {
        this.planoRepository = planoRepository;
        this.objetivoRepository = objetivoRepository;
    }

    public record InfoPlano(
            String nomePlano,
            boolean premium,
            int limiteMapas,
            int maxSolicitacoesIaMes,
            long maxTokensIaMes
    ) {
        public InfoPlano(String nomePlano, boolean premium, int limiteMapas) {
            this(nomePlano, premium, limiteMapas, 10, 500000L);
        }
    }

    /**
     * Verifica se o usuário possui uma assinatura ativa de um plano Premium.
     * Não engole erros de banco/infraestrutura: falhas de consulta são propagadas
     * como erro de serviço para não converter indevidamente assinantes Premium em Freemium.
     */
    @Transactional(readOnly = true)
    public boolean isPremium(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) {
            return false;
        }
        try {
            return planoRepository.findPlanoPremiumAtivoPorUsuarioId(usuario.getId()).isPresent();
        } catch (DataAccessException e) {
            LOGGER.error("Falha ao consultar assinaturas ativas para o usuário ID {}: {}", usuario.getId(), e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível verificar as permissões do plano no momento.", e);
        }
    }

    /**
     * Obtém a classificação e o limite de mapas ativos do usuário consultando o banco de dados.
     * Se possuir assinatura Premium ativa, obtém os limites do plano Premium correspondente.
     * Caso contrário, busca o plano Freemium padrão no banco de dados.
     * Não realiza fallback silencioso: se a configuração de plano ou limites estiver ausente, lança HTTP 500.
     */
    @Transactional(readOnly = true)
    public InfoPlano obterInfoPlano(Usuario usuario) {
        if (usuario == null || usuario.getId() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado.");
        }
        try {
            Optional<Plano> planoPremiumOpt = planoRepository.findPlanoPremiumAtivoPorUsuarioId(usuario.getId());
            if (planoPremiumOpt.isPresent()) {
                Plano plano = planoPremiumOpt.get();
                int limite = extrairLimiteMapas(plano);
                LimitesPlano limites = plano.getLimitesPlano();
                int maxSolicitacoes = (limites != null && limites.getMaxSolicitacoesIaMes() != null) ? limites.getMaxSolicitacoesIaMes() : 100;
                long maxTokens = (limites != null && limites.getMaxTokensIaMes() != null) ? limites.getMaxTokensIaMes() : 5000000L;
                return new InfoPlano(plano.getNome(), true, limite, maxSolicitacoes, maxTokens);
            }

            Plano planoFreemium = planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")
                    .orElseThrow(() -> {
                        LOGGER.error("Configuração do plano padrão Freemium não encontrada na tabela 'planos'.");
                        return new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Configuração do plano padrão não encontrada no sistema.");
                    });

            int limite = extrairLimiteMapas(planoFreemium);
            LimitesPlano limitesFreemium = planoFreemium.getLimitesPlano();
            int maxSolicitacoes = (limitesFreemium != null && limitesFreemium.getMaxSolicitacoesIaMes() != null) ? limitesFreemium.getMaxSolicitacoesIaMes() : 10;
            long maxTokens = (limitesFreemium != null && limitesFreemium.getMaxTokensIaMes() != null) ? limitesFreemium.getMaxTokensIaMes() : 500000L;
            return new InfoPlano(planoFreemium.getNome(), false, limite, maxSolicitacoes, maxTokens);
        } catch (DataAccessException e) {
            LOGGER.error("Falha ao consultar plano e limites para o usuário ID {}: {}", usuario.getId(), e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível verificar as permissões do plano no momento.", e);
        }
    }

    public int obterLimiteMapasAtivos(Usuario usuario) {
        return obterInfoPlano(usuario).limiteMapas();
    }

    /**
     * Validação compartilhada de limites de mapas ativos para criação manual e geração por IA.
     * Consulta o plano e os limites uma única vez no banco de dados, conta os mapas ativos
     * (excluindo CONCLUIDO e CANCELADO) e impede a criação caso o limite tenha sido atingido.
     */
    public InfoPlano validarLimiteParaCriacao(Usuario usuario) {
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado.");
        }

        // Obtém a classificação do plano e limite dinâmico do banco de dados
        InfoPlano plano = obterInfoPlano(usuario);

        // Mapas concluídos ou cancelados NÃO contam como ativos
        long mapasAtivos = objetivoRepository.countByUsuarioAndStatusNotIn(
                usuario,
                List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO)
        );

        if (mapasAtivos >= plano.limiteMapas()) {
            LOGGER.warn("Usuário ID {} atingiu o limite de mapas ativos ({}/{} no plano {})",
                    usuario.getId(), mapasAtivos, plano.limiteMapas(), plano.nomePlano());
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    String.format("Limite de mapas ativos atingido para o plano %s (%d/%d mapas ativos). Conclua ou cancele um mapa existente para criar novos.",
                            plano.nomePlano(), mapasAtivos, plano.limiteMapas())
            );
        }

        return plano;
    }

    private int extrairLimiteMapas(Plano plano) {
        if (plano == null) {
            LOGGER.error("Tentativa de extrair limites de plano nulo.");
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Configuração de plano inválida.");
        }
        LimitesPlano limites = plano.getLimitesPlano();
        if (limites == null || limites.getMaxObjetivos() == null) {
            LOGGER.error("Limites de mapas ativos não configurados para o plano '{}' (ID: {}).", plano.getNome(), plano.getId());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Configuração de limites do plano não encontrada no sistema.");
        }
        return limites.getMaxObjetivos();
    }
}
