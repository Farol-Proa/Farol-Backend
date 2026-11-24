package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.MapaArvoreDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class GenerationService {

    private final UsuarioRepository usuarioRepository;
    private final ObjetivoRepository objetivoRepository;
    private final AiProviderManager aiProviderManager;
    private final AiResponseValidator aiResponseValidator;
    private final MapaPersistenceService mapaPersistenceService;
    private final PlanoLimiteService planoLimiteService;

    public GenerationService(
            UsuarioRepository usuarioRepository,
            ObjetivoRepository objetivoRepository,
            AiProviderManager aiProviderManager,
            AiResponseValidator aiResponseValidator,
            MapaPersistenceService mapaPersistenceService,
            PlanoLimiteService planoLimiteService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.objetivoRepository = objetivoRepository;
        this.aiProviderManager = aiProviderManager;
        this.aiResponseValidator = aiResponseValidator;
        this.mapaPersistenceService = mapaPersistenceService;
        this.planoLimiteService = planoLimiteService;
    }

    /**
     * Orquestra a geração de mapas de estudo por IA.
     * IMPORTANTE: A chamada externa à IA é executada FORA de transação do banco de dados,
     * evitando reter conexões ou locks durante o tempo de resposta da rede/IA.
     */
    public MapaArvoreDTO gerarMapa(GerarMapaIaRequestDTO request, String email) {
        // 1. Identificação do usuário e verificação de e-mail confirmado
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));

        if (!usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Confirme seu e-mail antes de gerar mapas de estudo com inteligência artificial.");
        }

        // 2. Pré-validação rápida de limite para evitar chamadas desnecessárias à API externa
        long mapasAtivos = objetivoRepository.countByUsuarioAndStatusNotIn(
                usuario,
                List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO)
        );
        int limite = planoLimiteService.obterLimiteMapasAtivos(usuario);
        if (mapasAtivos >= limite) {
            String plano = planoLimiteService.isPremium(usuario) ? "Premium" : "Freemium";
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    String.format("Limite de mapas ativos atingido para o plano %s (%d/%d mapas ativos). Conclua ou cancele um mapa existente para criar novos.",
                            plano, mapasAtivos, limite)
            );
        }

        // 3. Chamada externa à IA (FORA DE TRANSAÇÃO DO BANCO)
        MapaIaResponseDTO bruto = aiProviderManager.gerarMapa(request);

        // 4. Validação e sanitização da árvore de ilhas e conexões
        MapaIaResponseDTO sanitizado = aiResponseValidator.validarESanitizar(bruto, request.getTitulo());

        // 5. Persistência atômica transacional com lock pessimista no usuário
        return mapaPersistenceService.persistirMapaGerado(sanitizado, email);
    }
}
