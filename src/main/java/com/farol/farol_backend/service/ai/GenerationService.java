package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.MapaArvoreDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import com.farol.farol_backend.model.SolicitacaoIa;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GenerationService {

    private final UsuarioRepository usuarioRepository;
    private final ObjetivoRepository objetivoRepository;
    private final AiProviderManager aiProviderManager;
    private final AiResponseValidator aiResponseValidator;
    private final MapaPersistenceService mapaPersistenceService;
    private final PlanoLimiteService planoLimiteService;
    private final CotaIaService cotaIaService;
    private final String defaultModel;
    private final boolean mockEnabled;

    public GenerationService(
            UsuarioRepository usuarioRepository,
            ObjetivoRepository objetivoRepository,
            AiProviderManager aiProviderManager,
            AiResponseValidator aiResponseValidator,
            MapaPersistenceService mapaPersistenceService,
            PlanoLimiteService planoLimiteService
    ) {
        this(usuarioRepository, objetivoRepository, aiProviderManager, aiResponseValidator,
                mapaPersistenceService, planoLimiteService, null, "gemini-3.8-flash", false);
    }

    @Autowired
    public GenerationService(
            UsuarioRepository usuarioRepository,
            ObjetivoRepository objetivoRepository,
            AiProviderManager aiProviderManager,
            AiResponseValidator aiResponseValidator,
            MapaPersistenceService mapaPersistenceService,
            PlanoLimiteService planoLimiteService,
            CotaIaService cotaIaService,
            @Value("${farol.ai.gemini.model:gemini-3.8-flash}") String defaultModel,
            @Value("${farol.ai.mock-enabled:false}") boolean mockEnabled
    ) {
        this.usuarioRepository = usuarioRepository;
        this.objetivoRepository = objetivoRepository;
        this.aiProviderManager = aiProviderManager;
        this.aiResponseValidator = aiResponseValidator;
        this.mapaPersistenceService = mapaPersistenceService;
        this.planoLimiteService = planoLimiteService;
        this.cotaIaService = cotaIaService;
        this.defaultModel = (defaultModel != null && !defaultModel.isBlank()) ? defaultModel.trim() : "gemini-3.8-flash";
        this.mockEnabled = mockEnabled;
    }

    /**
     * Orquestra a geração de mapas de estudo por IA.
     * IMPORTANTE:
     * - A reserva de cota é atômica com lock pessimista curto no banco.
     * - A chamada externa à IA e a validação são executadas FORA de transação do banco.
     * - Em caso de falha de qualquer natureza, a reserva é liberada (status FALHOU) sem consumir cota concluída.
     * - A persistência do mapa e a conclusão da cota com tokens reais ocorrem em transação atômica.
     */
    public MapaArvoreDTO gerarMapa(GerarMapaIaRequestDTO request, String email) {
        if (cotaIaService != null) {
            String modelo = mockEnabled ? "mock-pedagogico" : defaultModel;
            String provedor = mockEnabled ? "Mock" : "Google";

            // 1. Reserva atômica de cota (transação rápida com lock pessimista)
            SolicitacaoIa solicitacao = cotaIaService.reservarCotaIa(email, request, modelo, provedor);
            Long solicitacaoId = solicitacao.getId();

            // 2. Chamada externa à IA (FORA DE TRANSAÇÃO DO BANCO)
            RespostaIaCompletaDTO respostaIa;
            try {
                respostaIa = aiProviderManager.gerarMapaCompleto(request);
            } catch (Exception erro) {
                cotaIaService.registrarFalha(solicitacaoId, "Falha na geração do mapa.");
                throw erro;
            }

            // 3. Validação e sanitização da árvore de ilhas e conexões
            MapaIaResponseDTO sanitizado;
            try {
                sanitizado = aiResponseValidator.validarESanitizar(respostaIa.mapa(), request.getTitulo(), request.isGerarQuizzes());
            } catch (Exception erro) {
                cotaIaService.registrarFalha(solicitacaoId, "Resposta inválida da IA.");
                throw erro;
            }

            // 4. Persistência atômica transacional com lock pessimista e consolidação da cota
            try {
                return mapaPersistenceService.persistirMapaGerado(
                        sanitizado,
                        email,
                        solicitacaoId,
                        respostaIa.tokensEntrada(),
                        respostaIa.tokensSaida(),
                        respostaIa.respostaBrutaJson()
                );
            } catch (Exception erro) {
                cotaIaService.registrarFalha(solicitacaoId, "Falha na persistência do mapa.");
                throw erro;
            }
        }

        // Fluxo de fallback sem serviço de cotas (retrocompatibilidade direta com testes simples)
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));

        if (!usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Confirme seu e-mail antes de gerar mapas de estudo com inteligência artificial.");
        }

        planoLimiteService.validarLimiteParaCriacao(usuario);
        MapaIaResponseDTO bruto = aiProviderManager.gerarMapa(request);
        MapaIaResponseDTO sanitizado = aiResponseValidator.validarESanitizar(bruto, request.getTitulo(), request.isGerarQuizzes());
        return mapaPersistenceService.persistirMapaGerado(sanitizado, email);
    }
}
