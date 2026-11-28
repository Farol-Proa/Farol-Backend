package com.farol.farol_backend.service.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

final class AiHttpClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(AiHttpClient.class);
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private static final RestClient BASE_CLIENT = RestClient.builder().build();

    private final String provedor;
    private final RestClient clienteDeTeste;

    AiHttpClient(String provedor, RestClient clienteDeTeste) {
        this.provedor = provedor;
        this.clienteDeTeste = clienteDeTeste;
    }

    String post(String url, String cabecalho, String credencial, String json, Duration limite) {
        long limiteMs = Math.max(1, limite.toMillis());
        long inicio = System.nanoTime();
        try {
            return cliente(limiteMs).post().uri(url)
                    .header(cabecalho, credencial)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json)
                    .retrieve().body(String.class);
        } catch (RestClientResponseException erro) {
            LOGGER.warn("{} respondeu HTTP {}.", provedor, erro.getStatusCode().value());
            throw erro;
        } catch (RestClientException erro) {
            if (Thread.currentThread().isInterrupted()) {
                throw new AiTemporarilyUnavailableException();
            }
            // O Spring também encapsula falhas de leitura depois que chegam os cabeçalhos.
            if (!erro.contains(IOException.class)) {
                throw erro;
            }
            boolean expirou = erro.contains(HttpTimeoutException.class)
                    || erro.contains(SocketTimeoutException.class)
                    || Duration.ofNanos(System.nanoTime() - inicio).toMillis() >= limiteMs;
            if (expirou) {
                LOGGER.warn("{} excedeu o prazo de {} ms para responder.", provedor, limiteMs);
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "O provedor de IA demorou para responder.");
            }
            LOGGER.warn("Falha de conexão ou leitura na comunicação com {}.", provedor);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha na comunicação com o provedor de IA.");
        }
    }

    private RestClient cliente(long limiteMs) {
        if (clienteDeTeste != null) {
            return clienteDeTeste;
        }
        // A fábrica JDK encerra a leitura no prazo mesmo se o provedor continuar enviando bytes.
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(HTTP_CLIENT);
        factory.setReadTimeout(Duration.ofMillis(limiteMs));
        return BASE_CLIENT.mutate().requestFactory(factory).build();
    }
}
