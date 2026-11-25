package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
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
        if (mockEnabled) {
            LOGGER.info("Geração de IA executando exclusivamente com MOCK (farol.ai.mock-enabled=true)");
            return mockAiProvider.gerarMapa(request);
        }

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

        LOGGER.error("Chave da Google Gemini API não configurada no servidor e farol.ai.mock-enabled=false.");
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "O serviço de inteligência artificial não está configurado no servidor.");
    }

    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request) {
        if (mockEnabled) {
            LOGGER.info("Geração de IA executando exclusivamente com MOCK (farol.ai.mock-enabled=true)");
            RespostaIaCompletaDTO completa = mockAiProvider.gerarMapaCompleto(request);
            if (completa != null) {
                return completa;
            }
            MapaIaResponseDTO mapa = mockAiProvider.gerarMapa(request);
            return new RespostaIaCompletaDTO(mapa, 150, 850, "mock-pedagogico", "Mock", null);
        }

        if (geminiAiProvider.estaDisponivel()) {
            LOGGER.info("Geração de IA executando com GeminiAiProvider");
            try {
                return executarChamadaGeminiCompleta(request);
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
                    return executarChamadaGeminiCompleta(request);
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
                        return executarChamadaGeminiCompleta(request);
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

        LOGGER.error("Chave da Google Gemini API não configurada no servidor e farol.ai.mock-enabled=false.");
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "O serviço de inteligência artificial não está configurado no servidor.");
    }

    private RespostaIaCompletaDTO executarChamadaGeminiCompleta(GerarMapaIaRequestDTO request) {
        RespostaIaCompletaDTO completa = geminiAiProvider.gerarMapaCompleto(request);
        if (completa != null) {
            return completa;
        }
        MapaIaResponseDTO mapa = geminiAiProvider.gerarMapa(request);
        return new RespostaIaCompletaDTO(mapa, 200, 800, "gemini-3.8-flash", "Google", null);
    }

    private boolean deveReintentar(ResponseStatusException erro) {
        HttpStatusCode status = erro.getStatusCode();
        return status.equals(HttpStatus.TOO_MANY_REQUESTS)
                || status.equals(HttpStatus.GATEWAY_TIMEOUT)
                || status.equals(HttpStatus.BAD_GATEWAY)
                || status.is5xxServerError();
    }
}
