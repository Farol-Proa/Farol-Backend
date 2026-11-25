package com.farol.farol_backend;

import com.farol.farol_backend.dto.ObjetivoCadastroDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.OrigemCriacao;
import com.farol.farol_backend.model.PrioridadeObjetivo;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.model.StatusUsuario;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.ObjetivoService;
import com.farol.farol_backend.service.ai.MapaPersistenceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Teste de concorrência real entre criação manual de objetivo e persistência de mapa por IA.
 * Requer um banco MySQL ativo com o schema aplicado (configurado via profile 'test' em port 3307 ou SPRING_DATASOURCE_URL).
 *
 * Cenário:
 * Usuário Freemium possui 3 mapas ativos e dispara 2 requisições no exato mesmo milissegundo:
 * - Thread 1: Criação manual (ObjetivoService.cadastrarObjetivo)
 * - Thread 2: Persistência IA (MapaPersistenceService.persistirMapaGerado)
 *
 * Bloqueio pessimista (SELECT ... FOR UPDATE) deve serializar as duas requisições.
 * Resultado esperado:
 * - Exatamente 1 requisição com sucesso (HTTP 201).
 * - Exatamente 1 requisição barrada por limite com HTTP 400 ("Limite de mapas ativos atingido...").
 * - Contagem final no banco de exatamente 4 mapas ativos (nunca 5).
 */
@SpringBootTest
@ActiveProfiles("test")
@Tag("concorrencia-real-mysql")
public class ObjetivoConcorrenciaIntegrationTest {

    @Autowired(required = false)
    private ObjetivoService objetivoService;

    @Autowired(required = false)
    private MapaPersistenceService mapaPersistenceService;

    @Autowired(required = false)
    private UsuarioRepository usuarioRepository;

    @Autowired(required = false)
    private ObjetivoRepository objetivoRepository;

    @Test
    @DisplayName("Concorrência Real: Duas criações simultâneas em usuário com 3 mapas devem permitir apenas 1 criação e barrar a outra")
    void devePermitirApenasUmaCriacaoQuandoTentativasSimultaneasAtingemLimite() throws Exception {
        assertNotNull(objetivoService, "ObjetivoService deve estar disponível no contexto");
        assertNotNull(mapaPersistenceService, "MapaPersistenceService deve estar disponível no contexto");
        assertNotNull(usuarioRepository, "UsuarioRepository deve estar disponível no contexto");
        assertNotNull(objetivoRepository, "ObjetivoRepository deve estar disponível no contexto");

        String email = "concorrencia_real@farol.local";

        // Prepara usuário Freemium com e-mail confirmado
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            Usuario u = new Usuario();
            u.setNome("Usuário Concorrente");
            u.setEmail(email);
            u.setSenhaHash("$2a$10$abcdefghijklmnopqrstuvwxyz123456");
            u.setDataNascimento(LocalDate.of(2000, 1, 1));
            u.setStatus(StatusUsuario.ATIVO);
            u.setEmailVerificado(true);
            u.setVersaoSeguranca(0);
            u.setCriadoEm(LocalDateTime.now());
            u.setAtualizadoEm(LocalDateTime.now());
            return usuarioRepository.save(u);
        });

        // Limpa mapas anteriores do teste para garantir estado isolado
        objetivoRepository.deleteAll(objetivoRepository.findByUsuarioOrderByOrdemAsc(usuario));

        // Cria exatamente 3 mapas ativos iniciais
        for (int i = 1; i <= 3; i++) {
            Objetivo o = new Objetivo();
            o.setUsuario(usuario);
            o.setTitulo("Mapa Ativo " + i);
            o.setStatus(StatusObjetivo.EM_ANDAMENTO);
            o.setPrioridade(PrioridadeObjetivo.MEDIA);
            o.setOrigemCriacao(OrigemCriacao.MANUAL);
            o.setOrdem(i);
            objetivoRepository.save(o);
        }

        assertEquals(3, objetivoRepository.countByUsuarioAndStatusNotIn(
                usuario, List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO)));

        int numThreads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numThreads);

        AtomicInteger sucessos = new AtomicInteger(0);
        AtomicInteger rejeicoesPorLimite = new AtomicInteger(0);

        // Thread 1: Criação manual
        executor.submit(() -> {
            try {
                startLatch.await(); // Disparo simultâneo
                ObjetivoCadastroDTO dto = new ObjetivoCadastroDTO();
                dto.setTitulo("Tentativa Manual Concorrente");
                objetivoService.cadastrarObjetivo(dto, email);
                sucessos.incrementAndGet();
            } catch (ResponseStatusException ex) {
                if (ex.getStatusCode() == HttpStatus.BAD_REQUEST &&
                    ex.getReason() != null && ex.getReason().contains("Limite de mapas ativos atingido")) {
                    rejeicoesPorLimite.incrementAndGet();
                }
            } catch (Exception ignored) {
            } finally {
                doneLatch.countDown();
            }
        });

        // Thread 2: Persistência de mapa gerado por IA
        executor.submit(() -> {
            try {
                startLatch.await(); // Disparo simultâneo
                MapaIaResponseDTO.IlhaIaDTO ilha = new MapaIaResponseDTO.IlhaIaDTO(
                        "temp-1", "Ilha Concorrente", "Desc", 0, 100.0, 100.0, null, List.of(), List.of());
                MapaIaResponseDTO iaResponse = new MapaIaResponseDTO(
                        "Tentativa IA Concorrente", "Desc", 30, List.of(ilha), List.of());
                mapaPersistenceService.persistirMapaGerado(iaResponse, email);
                sucessos.incrementAndGet();
            } catch (ResponseStatusException ex) {
                if (ex.getStatusCode() == HttpStatus.BAD_REQUEST &&
                    ex.getReason() != null && ex.getReason().contains("Limite de mapas ativos atingido")) {
                    rejeicoesPorLimite.incrementAndGet();
                }
            } catch (Exception ignored) {
            } finally {
                doneLatch.countDown();
            }
        });

        // Libera ambas as threads no mesmo instante
        startLatch.countDown();
        boolean finished = doneLatch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertTrue(finished, "As threads concorrentes devem finalizar em menos de 10s");
        assertEquals(1, sucessos.get(), "Exatamente 1 criação deve obter sucesso");
        assertEquals(1, rejeicoesPorLimite.get(), "Exatamente 1 criação deve ser rejeitada por limite de mapas ativos");

        long mapasFinais = objetivoRepository.countByUsuarioAndStatusNotIn(
                usuario, List.of(StatusObjetivo.CONCLUIDO, StatusObjetivo.CANCELADO));
        assertEquals(4, mapasFinais, "O banco deve conter exatamente 4 mapas ativos, nunca ultrapassando o limite Freemium");
    }
}
