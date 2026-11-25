package com.farol.farol_backend;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.MapaArvoreDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.SolicitacaoIaRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.ai.GenerationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@SpringBootTest
@ActiveProfiles("test")
@Tag("gemini-real-api")
public class GeminiRealApiIntegrationTest {

    private static final Logger LOGGER = LoggerFactory.getLogger(GeminiRealApiIntegrationTest.class);

    @Autowired(required = false)
    private GenerationService generationService;

    @Autowired(required = false)
    private UsuarioRepository usuarioRepository;

    @Autowired(required = false)
    private ObjetivoRepository objetivoRepository;

    @Autowired(required = false)
    private SolicitacaoIaRepository solicitacaoIaRepository;

    @Test
    @DisplayName("Integração Real Gemini: Deve gerar trilha estruturada e registrar consumo real de tokens no banco de teste")
    void deveGerarMapaComGeminiRealEConsolidarConsumoNoBanco() {
        assertNotNull(generationService, "GenerationService deve estar carregado no contexto Spring");
        assertNotNull(usuarioRepository, "UsuarioRepository deve estar carregado no contexto Spring");
        assertNotNull(objetivoRepository, "ObjetivoRepository deve estar carregado no contexto Spring");
        assertNotNull(solicitacaoIaRepository, "SolicitacaoIaRepository deve estar carregado no contexto Spring");

        String apiKey = System.getenv("AI_GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            apiKey = System.getProperty("farol.ai.gemini.api-key");
        }

        assumeTrue(apiKey != null && !apiKey.isBlank(), "Teste abortado: AI_GEMINI_API_KEY não configurada no ambiente.");

        String email = "gemini_real_test@farol.local";

        // Prepara usuário de teste isolado com e-mail confirmado
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            Usuario u = new Usuario();
            u.setNome("Usuário Teste Real Gemini");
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

        // Limpa mapas anteriores do usuário para garantir isolamento
        objetivoRepository.deleteAll(objetivoRepository.findByUsuarioOrderByOrdemAsc(usuario));

        List<SolicitacaoIa> antes = solicitacaoIaRepository.findAll().stream()
                .filter(s -> s.getUsuario() != null && s.getUsuario().getId().equals(usuario.getId()) && s.getStatus() == StatusSolicitacaoIa.CONCLUIDA)
                .toList();
        long concluidasAntes = antes.size();
        long tokensAntes = antes.stream().mapToLong(SolicitacaoIa::getTotalTokens).sum();

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO(
                "Aprender Docker e Containers",
                "Iniciante",
                "Conhecimento básico de terminal Linux",
                8,
                4,
                "Foco em exemplos práticos e comandos essenciais"
        );

        long inicioMs = System.currentTimeMillis();
        LOGGER.info("Iniciando chamada real à Google Gemini API...");

        MapaArvoreDTO resultado = generationService.gerarMapa(request, email);
        long duracaoMs = System.currentTimeMillis() - inicioMs;

        LOGGER.info("Geração com Gemini API concluída em {}ms", duracaoMs);

        // Validações do mapa retornado
        assertNotNull(resultado, "Mapa gerado não deve ser nulo");
        assertNotNull(resultado.id(), "ID do mapa persistido deve existir");
        assertNotNull(resultado.titulo(), "Título do mapa não deve ser nulo");

        assertNotNull(resultado.etapas(), "Lista de etapas (ilhas) não deve ser nula");
        assertTrue(resultado.etapas().size() >= 3 && resultado.etapas().size() <= 5,
                "Quantidade de ilhas geradas pelo Gemini deve estar entre 3 e 5. Obtido: " + resultado.etapas().size());

        int totalTopicos = resultado.etapas().stream().mapToInt(e -> e.topicos() != null ? e.topicos().size() : 0).sum();
        int totalTarefas = resultado.etapas().stream().mapToInt(e -> e.tarefas() != null ? e.tarefas().size() : 0).sum();
        assertTrue(totalTopicos > 0, "Trilha deve conter tópicos persistidos nas ilhas");
        assertTrue(totalTarefas > 0, "Trilha deve conter tarefas persistidas nas ilhas");

        assertNotNull(resultado.conexoes(), "Lista de conexões não deve ser nula");
        assertFalse(resultado.conexoes().isEmpty(), "Trilha deve conter conexões direcionadas");

        // Validações da solicitação e dos tokens reais persistidos no banco farol_test
        List<SolicitacaoIa> solicitacoes = solicitacaoIaRepository.findAll().stream()
                .filter(s -> s.getUsuario() != null && s.getUsuario().getId().equals(usuario.getId()))
                .toList();

        assertFalse(solicitacoes.isEmpty(), "Deve existir registro de SolicitacaoIa no banco");
        SolicitacaoIa ultima = solicitacoes.get(solicitacoes.size() - 1);

        assertEquals(StatusSolicitacaoIa.CONCLUIDA, ultima.getStatus(), "Status da solicitação deve ser CONCLUIDA");
        assertTrue(ultima.getTokensEntrada() > 0, "Tokens de entrada devem ser maiores que 0. Obtido: " + ultima.getTokensEntrada());
        assertTrue(ultima.getTokensSaida() > 0, "Tokens de saída devem ser maiores que 0. Obtido: " + ultima.getTokensSaida());
        assertNotNull(ultima.getConcluidaEm(), "Data de conclusão deve estar preenchida");
        assertNotNull(ultima.getModelo(), "Modelo associado deve estar preenchido");
        assertEquals("gemini-3.8-flash", ultima.getModelo().getNomeModelo(), "Nome do modelo deve ser gemini-3.8-flash");
        assertEquals("Google", ultima.getModelo().getProvedor().getNome(), "Provedor deve ser Google");

        List<SolicitacaoIa> depois = solicitacaoIaRepository.findAll().stream()
                .filter(s -> s.getUsuario() != null && s.getUsuario().getId().equals(usuario.getId()) && s.getStatus() == StatusSolicitacaoIa.CONCLUIDA)
                .toList();
        long concluidasDepois = depois.size();
        long tokensDepois = depois.stream().mapToLong(SolicitacaoIa::getTotalTokens).sum();

        assertEquals(concluidasAntes + 1, concluidasDepois, "Deve haver exatamente 1 solicitação concluída a mais");
        assertEquals(tokensAntes + ultima.getTotalTokens(), tokensDepois, "Total de tokens deve ser consolidado corretamente");

        LOGGER.info("=== RELATÓRIO DO TESTE REAL GEMINI ===");
        LOGGER.info("Modelo Utilizado: {}", ultima.getModelo().getNomeModelo());
        LOGGER.info("ID do Mapa Gerado: {}", resultado.id());
        LOGGER.info("Título: {}", resultado.titulo());
        LOGGER.info("Ilhas Geradas: {}", resultado.etapas().size());
        LOGGER.info("Tópicos Gerados: {}", totalTopicos);
        LOGGER.info("Tarefas Geradas: {}", totalTarefas);
        LOGGER.info("Conexões Geradas: {}", resultado.conexoes().size());
        LOGGER.info("Tokens de Entrada (Prompt): {}", ultima.getTokensEntrada());
        LOGGER.info("Tokens de Saída (Candidatos): {}", ultima.getTokensSaida());
        LOGGER.info("Consumo Total de Tokens: {}", ultima.getTotalTokens());
        LOGGER.info("Cota Concluída Antes: {} solicitações, {} tokens", concluidasAntes, tokensAntes);
        LOGGER.info("Cota Concluída Depois: {} solicitações, {} tokens", concluidasDepois, tokensDepois);
        LOGGER.info("Tempo Total de Resposta da IA + Persistência: {}ms", duracaoMs);
        LOGGER.info("Status da Solicitação no Banco: {}", ultima.getStatus());
        LOGGER.info("=======================================");
    }
}
