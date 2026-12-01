package com.farol.farol_backend;

import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.MapaArvoreDTO;
import com.farol.farol_backend.dto.ai.MapaIaResponseDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.service.MapaArvoreService;
import com.farol.farol_backend.service.ai.AiProviderManager;
import com.farol.farol_backend.service.ai.AiResponseValidator;
import com.farol.farol_backend.service.ai.GenerationService;
import com.farol.farol_backend.service.ai.MapaPersistenceService;
import com.farol.farol_backend.service.ai.PlanoLimiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GenerationServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ObjetivoRepository objetivoRepository;
    @Mock
    private EtapaRepository etapaRepository;
    @Mock
    private ConexaoEtapasRepository conexaoEtapasRepository;
    @Mock
    private TopicoRepository topicoRepository;
    @Mock
    private TarefaRepository tarefaRepository;
    @Mock
    private AiProviderManager aiProviderManager;
    @Mock
    private PlanoRepository planoRepository;
    @Mock
    private MapaArvoreService mapaArvoreService;

    private PlanoLimiteService planoLimiteService;
    private MapaPersistenceService mapaPersistenceService;
    private AiResponseValidator aiResponseValidator;
    private GenerationService generationService;

    private Plano criarPlanoMock(Long id, String nome, int limiteMapas) {
        Plano plano = new Plano();
        plano.setId(id);
        plano.setNome(nome);
        plano.setAtivo(true);
        LimitesPlano limites = new LimitesPlano();
        limites.setId(id);
        limites.setPlano(plano);
        limites.setMaxObjetivos(limiteMapas);
        limites.setMaxSolicitacoesIaMes(10);
        limites.setMaxTokensIaMes(500000L);
        plano.setLimitesPlano(limites);
        return plano;
    }

    @BeforeEach
    void setUp() {
        planoLimiteService = new PlanoLimiteService(planoRepository, objetivoRepository);
        mapaPersistenceService = new MapaPersistenceService(
                usuarioRepository,
                objetivoRepository,
                etapaRepository,
                conexaoEtapasRepository,
                topicoRepository,
                tarefaRepository,
                planoLimiteService,
                mapaArvoreService
        );
        aiResponseValidator = new AiResponseValidator(new ObjectMapper());
        generationService = new GenerationService(
                usuarioRepository,
                objetivoRepository,
                aiProviderManager,
                aiResponseValidator,
                mapaPersistenceService,
                planoLimiteService
        );
    }

    @Test
    @DisplayName("Deve barrar usuário com e-mail não verificado")
    void deveBarrarUsuarioComEmailNaoVerificado() {
        Usuario usuario = new Usuario();
        usuario.setEmail("usuario@farol.local");
        usuario.setEmailVerificado(false);

        when(usuarioRepository.findByEmailIgnoreCase("usuario@farol.local")).thenReturn(Optional.of(usuario));

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Java", "Iniciante", null, 10, 8, null);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> generationService.gerarMapa(request, "usuario@farol.local")
        );

        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("Confirme seu e-mail"));
        verifyNoInteractions(aiProviderManager);
    }

    @Test
    @DisplayName("Deve barrar geração quando usuário Freemium atingir o limite de 4 mapas ativos")
    void deveBarrarQuandoLimiteFreemiumAtingido() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 10L);
        usuario.setEmail("free@farol.local");
        usuario.setEmailVerificado(true);

        Plano freemium = criarPlanoMock(1L, "Freemium", 4);
        when(usuarioRepository.findByEmailIgnoreCase("free@farol.local")).thenReturn(Optional.of(usuario));
        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(10L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(freemium));
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), any())).thenReturn(4L); // Já tem 4 ativos

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Novo Objetivo", "Iniciante", null, 10, 8, null);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> generationService.gerarMapa(request, "free@farol.local")
        );

        assertEquals(400, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("Limite de mapas ativos atingido para o plano Freemium (4/4 mapas ativos)"));
        verifyNoInteractions(aiProviderManager);
    }

    @Test
    @DisplayName("Deve permitir criação para usuário Premium que possui até 7 mapas ativos, mas barrar no 8º")
    void devePermitirAte8MapasParaPremiumEBarrarAcima() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 20L);
        usuario.setEmail("premium@farol.local");
        usuario.setEmailVerificado(true);

        Plano premium = criarPlanoMock(2L, "PREMIUM MENSAL", 8);
        when(usuarioRepository.findByEmailIgnoreCase("premium@farol.local")).thenReturn(Optional.of(usuario));
        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(20L)).thenReturn(Optional.of(premium));
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), any())).thenReturn(8L); // Já tem 8 ativos

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("9º Mapa", "Iniciante", null, 10, 8, null);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> generationService.gerarMapa(request, "premium@farol.local")
        );

        assertEquals(400, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("Limite de mapas ativos atingido para o plano PREMIUM MENSAL (8/8 mapas ativos)"));
        verifyNoInteractions(aiProviderManager);
    }

    @Test
    @DisplayName("Deve chamar IA fora de transação e persistir com sucesso quando dentro dos limites")
    void devePersistirMapaGeradoComSucesso() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 1L);
        usuario.setEmail("verificado@farol.local");
        usuario.setEmailVerificado(true);

        Plano freemium = criarPlanoMock(1L, "Freemium", 4);
        when(usuarioRepository.findByEmailIgnoreCase("verificado@farol.local")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByEmailForUpdate("verificado@farol.local")).thenReturn(Optional.of(usuario));
        when(planoRepository.findPlanoPremiumAtivoPorUsuarioId(1L)).thenReturn(Optional.empty());
        when(planoRepository.findByNomeIgnoreCaseAndAtivoTrue("Freemium")).thenReturn(Optional.of(freemium));
        when(objetivoRepository.countByUsuarioAndStatusNotIn(eq(usuario), any())).thenReturn(2L); // Tem 2 de 4 ativos

        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender Spring Boot", "Iniciante", "Java", 10, 8, "Prática");

        MapaIaResponseDTO.IlhaIaDTO ilha1 = new MapaIaResponseDTO.IlhaIaDTO(
                "temp-1", "Fundamentos", "Desc 1", 0, 150.0, 120.0, null,
                List.of(new MapaIaResponseDTO.TopicoIaDTO("Topico 1", "Desc", true)),
                List.of(new MapaIaResponseDTO.TarefaIaDTO("Tarefa 1", "Desc", true, 3))
        );
        MapaIaResponseDTO.IlhaIaDTO ilha2 = new MapaIaResponseDTO.IlhaIaDTO(
                "temp-2", "APIs REST", "Desc 2", 1, 480.0, 120.0, null,
                List.of(new MapaIaResponseDTO.TopicoIaDTO("Topico 2", "Desc", false)),
                List.of(new MapaIaResponseDTO.TarefaIaDTO("Tarefa 2", "Desc", false, 7))
        );

        MapaIaResponseDTO iaResponse = new MapaIaResponseDTO(
                "Trilha Spring Boot", "Descrição da trilha", 60,
                List.of(ilha1, ilha2),
                List.of(new MapaIaResponseDTO.ConexaoIaDTO("temp-1", "temp-2"))
        );

        when(aiProviderManager.gerarMapa(request)).thenReturn(iaResponse);

        when(objetivoRepository.save(any(Objetivo.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(etapaRepository.save(any(Etapa.class))).thenAnswer(invocation -> {
            Etapa e = invocation.getArgument(0);
            ReflectionTestUtils.setField(e, "id", System.nanoTime());
            return e;
        });

        MapaArvoreDTO arvoreEsperada = new MapaArvoreDTO(
                1L, "Trilha Spring Boot", "Descrição da trilha", "NAO_INICIADO",
                LocalDate.now().plusDays(60), "MEDIA", List.of(), List.of(), null
        );
        when(mapaArvoreService.buscar(any(), eq("verificado@farol.local"))).thenReturn(arvoreEsperada);

        MapaArvoreDTO resultado = generationService.gerarMapa(request, "verificado@farol.local");

        assertNotNull(resultado);
        assertEquals("Trilha Spring Boot", resultado.titulo());

        verify(objetivoRepository).save(any(Objetivo.class));
        verify(etapaRepository, times(2)).save(any(Etapa.class));
        verify(topicoRepository, times(2)).save(any(Topico.class));
        verify(tarefaRepository, times(2)).save(any(Tarefa.class));
        verify(conexaoEtapasRepository, times(1)).save(any(ConexaoEtapas.class));
    }
}
