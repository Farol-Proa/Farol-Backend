package com.farol.farol_backend.service.ai;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.dto.ai.RespostaIaCompletaDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Service
public class AiProviderManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(AiProviderManager.class);
    private static final String DEFAULT_PROVIDER_ORDER = "gemini,nvidia,zai,openrouter";
    private static final int DEFAULT_MAX_ATTEMPTS = 6;
    private static final int DEFAULT_TOTAL_TIMEOUT_SECONDS = 100;
    public static final int MAX_WAIT_RETRY_SECONDS = 2;
    static final long BASE_BACKOFF_MS = 100;
    static final long MAX_BACKOFF_MS = 1_000;
    private final GeminiAiProvider gemini;
    private final NvidiaAiProvider nvidia;
    private final ZaiAiProvider zai;
    private final OpenRouterAiProvider openRouter;
    private final MockAiProvider mock;
    private final boolean mockEnabled;
    private final List<String> providerOrder;
    private final int maxAttempts;
    private final Duration totalTimeout;
    private final AiResponseValidator validator;

    /** Kept for direct unit tests and older callers; Spring uses the fully configured constructor. */
    public AiProviderManager(GeminiAiProvider gemini, MockAiProvider mock, boolean mockEnabled) {
        this(gemini, null, null, mock, mockEnabled, "gemini", DEFAULT_MAX_ATTEMPTS, null);
    }

    public AiProviderManager(GeminiAiProvider gemini, NvidiaAiProvider nvidia,
                             OpenRouterAiProvider openRouter, MockAiProvider mock,
                             boolean mockEnabled, String providerOrder, int maxAttempts, AiResponseValidator validator) {
        this(gemini, nvidia, null, openRouter, mock, mockEnabled, providerOrder, maxAttempts,
                DEFAULT_TOTAL_TIMEOUT_SECONDS, validator);
    }

    @Autowired
    public AiProviderManager(GeminiAiProvider gemini, NvidiaAiProvider nvidia, ZaiAiProvider zai,
                             OpenRouterAiProvider openRouter, MockAiProvider mock,
                             @Value("${farol.ai.mock-enabled:false}") boolean mockEnabled,
                             @Value("${farol.ai.provider-order:" + DEFAULT_PROVIDER_ORDER + "}") String providerOrder,
                             @Value("${farol.ai.max-attempts:" + DEFAULT_MAX_ATTEMPTS + "}") int maxAttempts,
                             @Value("${farol.ai.total-timeout-seconds:" + DEFAULT_TOTAL_TIMEOUT_SECONDS + "}") int totalTimeoutSeconds,
                             AiResponseValidator validator) {
        this.gemini = gemini;
        this.nvidia = nvidia;
        this.zai = zai;
        this.openRouter = openRouter;
        this.mock = mock;
        this.mockEnabled = mockEnabled;
        this.validator = validator;
        this.providerOrder = split(providerOrder);
        this.maxAttempts = Math.max(1, Math.min(maxAttempts, 12));
        this.totalTimeout = Duration.ofSeconds(totalTimeoutSeconds > 0 ? totalTimeoutSeconds : DEFAULT_TOTAL_TIMEOUT_SECONDS);
    }

    public RespostaIaCompletaDTO gerarMapaCompleto(GerarMapaIaRequestDTO request) {
        if (mockEnabled) {
            LOGGER.info("Geração de IA executando com o provedor MOCK.");
            RespostaIaCompletaDTO result = mock.gerarMapaCompleto(request);
            if (result != null) return result;
            MapaIaResponseDTO mapa = mock.gerarMapa(request);
            return new RespostaIaCompletaDTO(mapa, 0, 0, "mock-pedagogico", "Mock", null);
        }

        List<ConfiguredAttempt> attempts = new ArrayList<>();
        for (String name : providerOrder) {
            switch (name) {
                case "gemini" -> addGemini(attempts);
                case "nvidia" -> addCompatible(attempts, nvidia);
                case "zai" -> addCompatible(attempts, zai);
                case "openrouter" -> addCompatible(attempts, openRouter);
                default -> LOGGER.warn("Provedor de IA desconhecido na ordem configurada: {}", name);
            }
        }
        if (attempts.isEmpty()) throw new AiNotConfiguredException();

        int limit = Math.min(maxAttempts, attempts.size());
        long inicio = System.nanoTime();
        long prazoFinal = inicio + totalTimeout.toNanos();
        for (int i = 0; i < limit; i++) {
            long tempoRestante = prazoFinal - System.nanoTime();
            if (tempoRestante <= 0) {
                LOGGER.warn("Prazo total de geração de IA atingido antes da tentativa {}/{}.", i + 1, limit);
                break;
            }
            // Cada configuração restante recebe parte do tempo. O tempo poupado passa para a próxima.
            Duration prazoTentativa = Duration.ofNanos(Math.max(1, tempoRestante / (limit - i)));
            ConfiguredAttempt attempt = attempts.get(i);
            LOGGER.info("Tentativa de IA {}/{} iniciada: provedor={}, modelo={}, quiz={}, tempo disponível={} ms.",
                    i + 1, limit, attempt.providerName, attempt.model, request.isGerarQuizzes(), prazoTentativa.toMillis());
            long inicioTentativa = System.nanoTime();
            Long retryAfter = null;
            try {
                RespostaIaCompletaDTO result = attempt.operation.execute(request, prazoTentativa);
                if (result == null || result.mapa() == null) throw new IllegalArgumentException("AI output is empty");
                if (validator != null) {
                    MapaIaResponseDTO valid = validator.validarESanitizar(result.mapa(), request.getTitulo(), request.isGerarQuizzes());
                    result = new RespostaIaCompletaDTO(valid, result.tokensEntrada(), result.tokensSaida(),
                            result.modelo(), result.provedor(), result.respostaBrutaJson());
                }
                if (i > 0) LOGGER.info("Fallback de IA selecionado: provedor={}, modelo={}", attempt.providerName, result.modelo());
                return result;
            } catch (AiRateLimitException e) {
                retryAfter = e.getRetryAfterSeconds();
                registrarFalha(attempt, 429, inicioTentativa);
            } catch (AiTemporarilyUnavailableException e) {
                throw e;
            } catch (ResponseStatusException e) {
                int status = e.getStatusCode().value();
                if (!isFallbackStatus(status)) {
                    LOGGER.warn("Falha não elegível no provedor {} para o modelo {} (HTTP {}); fallback interrompido.",
                            attempt.providerName, attempt.model, status);
                    throw e;
                }
                registrarFalha(attempt, status, inicioTentativa);
            } catch (IllegalArgumentException e) {
                LOGGER.warn("Mapa inválido recebido: provedor={}, modelo={}.",
                        attempt.providerName, attempt.model);
            } catch (ResourceAccessException e) {
                registrarFalha(attempt, 504, inicioTentativa);
            }
            if (i + 1 < limit) {
                aguardarProximaTentativa(i + 1, retryAfter, prazoFinal);
            }
        }
        LOGGER.warn("Geração de IA encerrada sem mapa válido após {} ms.", millisDesde(inicio));
        throw new AiTemporarilyUnavailableException();
    }

    public MapaIaResponseDTO gerarMapa(GerarMapaIaRequestDTO request) {
        return gerarMapaCompleto(request).mapa();
    }

    private boolean isFallbackStatus(int status) {
        return (status >= 500 && status < 600) || status == 401 || status == 403 || status == 404
                || status == 408 || status == 410 || status == 429;
    }

    private void registrarFalha(ConfiguredAttempt tentativa, int status, long inicio) {
        LOGGER.warn("Tentativa de IA falhou: provedor={}, modelo={}, HTTP {}, duração={} ms.",
                tentativa.providerName, tentativa.model, status, millisDesde(inicio));
    }

    private static long millisDesde(long inicio) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inicio);
    }

    private void addGemini(List<ConfiguredAttempt> attempts) {
        if (gemini == null || !gemini.estaDisponivel()) return;
        for (String key : gemini.getApiKeys()) for (String model : gemini.getModels()) {
            attempts.add(new ConfiguredAttempt("GEMINI", model,
                    (request, prazo) -> gemini.gerarMapaCompleto(request, key, model, prazo)));
        }
    }

    private void addCompatible(List<ConfiguredAttempt> attempts, OpenAiCompatibleAiProvider provider) {
        if (provider == null || !provider.estaDisponivel()) return;
        for (String key : provider.getApiKeys()) {
            List<String> models = provider.usesModelsArrayFallback()
                    ? List.of(provider.getModels().get(0)) : provider.getModels();
            for (String model : models) {
                attempts.add(new ConfiguredAttempt(provider.getNome(), model,
                        (request, prazo) -> provider.gerarMapaCompleto(request, key, model, prazo)));
            }
        }
    }

    private void aguardarProximaTentativa(int failedAttempts, Long retryAfter, long prazoFinal) {
        long disponivelMs = TimeUnit.NANOSECONDS.toMillis(prazoFinal - System.nanoTime());
        if (disponivelMs <= 1) return;
        long esperaMs = backoffComJitterMs(failedAttempts);
        if (retryAfter != null && retryAfter >= 0 && retryAfter <= MAX_WAIT_RETRY_SECONDS) {
            long retryMs = TimeUnit.SECONDS.toMillis(retryAfter);
            if (retryMs < disponivelMs / 2) esperaMs = retryMs;
        }
        long pausaMs = Math.min(esperaMs, disponivelMs / 2);
        if (pausaMs > 0) sleep(pausaMs);
    }

    static long limiteBackoffMs(int failedAttempts) {
        int exponent = Math.min(Math.max(failedAttempts - 1, 0), 30);
        long exponential = BASE_BACKOFF_MS << exponent;
        return Math.min(exponential, MAX_BACKOFF_MS);
    }

    static long backoffComJitterMs(int failedAttempts) {
        long capMs = limiteBackoffMs(failedAttempts);
        return ThreadLocalRandom.current().nextLong(capMs + 1);
    }
    private void sleep(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new AiTemporarilyUnavailableException(); }
    }

    private static List<String> split(String value) {
        String order = value == null || value.isBlank() ? DEFAULT_PROVIDER_ORDER : value;
        return Arrays.stream(order.split(","))
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .map(name -> name.toLowerCase(Locale.ROOT))
                .distinct()
                .toList();
    }

    @FunctionalInterface
    private interface Attempt {
        RespostaIaCompletaDTO execute(GerarMapaIaRequestDTO request, Duration prazo);
    }

    private record ConfiguredAttempt(String providerName, String model, Attempt operation) {}
}
