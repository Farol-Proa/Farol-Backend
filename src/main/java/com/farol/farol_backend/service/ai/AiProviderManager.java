package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AiProviderManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiProviderManager.class);

    public static final int MAX_WAIT_RETRY_SECONDS = 5;
    public static final long DEFAULT_RETRY_WAIT_MS = 1500L;

    private final GeminiAiProvider geminiAiProvider;
    private final MockAiProvider mockAiProvider;
    private final boolean mockEnabled;

    public AiProviderManager(
            GeminiAiProvider geminiAiProvider,
            MockAiProvider mockAiProvider,
            @Value("${farol.ai.mock-enabled:false}") boolean mockEnabled
    ) {
        this.geminiAiProvider = geminiAiProvider;
        this.mockAiProvider = mockAiProvider;
        this.mockEnabled = mockEnabled;
    }

    public MapaIaResponseDTO gerarMapa(GerarMapaIaRequestDTO request) {
        // 1. Se mock-enabled for true, utiliza exclusivamente o MockAiProvider
        if (mockEnabled) {
            LOGGER.info("Geração de IA executando exclusivamente com MOCK (farol.ai.mock-enabled=true)");
            return mockAiProvider.gerarMapa(request);
        }

        // 2. Se mock-enabled for false e a chave Gemini estiver configurada, utiliza o GeminiAiProvider
        if (geminiAiProvider.estaDisponivel()) {
            LOGGER.info("Geração de IA executando com GeminiAiProvider");
            try {
                return geminiAiProvider.gerarMapa(request);
            } catch (AiRateLimitException erro) {
                Long retryAfter = erro.getRetryAfterSeconds();
                if (retryAfter != null && retryAfter > MAX_WAIT_RETRY_SECONDS) {
                    LOGGER.warn("Cota excedida com Retry-After de {}s (acima do limite seguro de espera de {}s). Não reintentando.",
                            retryAfter, MAX_WAIT_RETRY_SECONDS);
                    throw erro;
                }

                long waitMs = (retryAfter != null && retryAfter > 0) ? (retryAfter * 1000L) : DEFAULT_RETRY_WAIT_MS;
                LOGGER.warn("Cota excedida (HTTP 429). Executando retry único após {}ms...", waitMs);
                try {
                    Thread.sleep(waitMs);
                    return geminiAiProvider.gerarMapa(request);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw erro;
                } catch (Exception retryErro) {
                    LOGGER.error("Retry após HTTP 429 também falhou.");
                    throw retryErro;
                }
            } catch (ResponseStatusException erro) {
                if (deveReintentar(erro)) {
                    LOGGER.warn("Falha transitória com Gemini (status {}). Executando retry único...", erro.getStatusCode());
                    try {
                        Thread.sleep(DEFAULT_RETRY_WAIT_MS);
                        return geminiAiProvider.gerarMapa(request);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw erro;
                    } catch (Exception retryErro) {
                        LOGGER.error("Retry com Gemini também falhou.");
                        throw retryErro;
                    }
                }
                throw erro;
            } catch (Exception erro) {
                LOGGER.error("Falha inesperada no provedor de IA.");
                throw erro;
            }
        }

        // 3. Se mock-enabled for false e a chave estiver ausente, retorna erro de configuração do serviço
        LOGGER.error("Chave da Google Gemini API não configurada no servidor e farol.ai.mock-enabled=false.");
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "O serviço de inteligência artificial não está configurado no servidor.");
    }

    private boolean deveReintentar(ResponseStatusException erro) {
        HttpStatusCode status = erro.getStatusCode();
        return status.equals(HttpStatus.TOO_MANY_REQUESTS)
                || status.equals(HttpStatus.GATEWAY_TIMEOUT)
                || status.equals(HttpStatus.BAD_GATEWAY)
                || status.is5xxServerError();
    }
}
