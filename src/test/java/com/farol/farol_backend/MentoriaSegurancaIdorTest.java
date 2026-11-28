package com.farol.farol_backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.farol.farol_backend.dto.*;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.service.ContaTokenService;
import com.farol.farol_backend.service.MapaArvoreService;
import com.farol.farol_backend.service.MentoriaService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class MentoriaSegurancaIdorTest {

    private PerfilMentorRepository perfilMentorRepository;
    private SolicitacaoMentoriaRepository solicitacaoMentoriaRepository;
    private VinculoMentoriaRepository vinculoMentoriaRepository;
    private UsuarioRepository usuarioRepository;
    private PasswordEncoder passwordEncoder;
    private ContaTokenService contaTokenService;
    private MensagemMentoriaRepository mensagemMentoriaRepository;
    private ReuniaoMentoriaRepository reuniaoMentoriaRepository;
    private OrientacaoMentoriaRepository orientacaoMentoriaRepository;
    private ObjetivoRepository objetivoRepository;
    private MapaArvoreService mapaArvoreService;

    private MentoriaService mentoriaService;

    // Vínculo 1: Mentor A (ID 1) + Mentorado A (ID 10)
    private Usuario usuarioMentorA;
    private PerfilMentor perfilMentorA;
    private Usuario usuarioMentoradoA;
    private VinculoMentoria vinculo1;

    // Vínculo 2: Mentor B (ID 2) + Mentorado B (ID 20)
    private Usuario usuarioMentorB;
    private PerfilMentor perfilMentorB;
    private Usuario usuarioMentoradoB;
    private VinculoMentoria vinculo2;

    // Invasor (Hacker / Usuário não autorizado)
    private Usuario usuarioInvasor;

    @BeforeEach
    void setUp() {
        perfilMentorRepository = mock(PerfilMentorRepository.class);
        solicitacaoMentoriaRepository = mock(SolicitacaoMentoriaRepository.class);
        vinculoMentoriaRepository = mock(VinculoMentoriaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        contaTokenService = mock(ContaTokenService.class);
        mensagemMentoriaRepository = mock(MensagemMentoriaRepository.class);
        reuniaoMentoriaRepository = mock(ReuniaoMentoriaRepository.class);
        orientacaoMentoriaRepository = mock(OrientacaoMentoriaRepository.class);
        objetivoRepository = mock(ObjetivoRepository.class);
        mapaArvoreService = mock(MapaArvoreService.class);

        mentoriaService = new MentoriaService(
                perfilMentorRepository,
                solicitacaoMentoriaRepository,
                vinculoMentoriaRepository,
                usuarioRepository,
                passwordEncoder,
                contaTokenService,
                null,
                null,
                mensagemMentoriaRepository,
                reuniaoMentoriaRepository,
                orientacaoMentoriaRepository,
                objetivoRepository,
                mapaArvoreService,
                "admin@farol.local",
                "http://localhost:5173",
                7
        );

        // Mentor A
        usuarioMentorA = new Usuario();
        ReflectionTestUtils.setField(usuarioMentorA, "id", 1L);
        usuarioMentorA.setEmail("mentorA@teste.com");
        usuarioMentorA.setNome("Mentor A");

        perfilMentorA = new PerfilMentor();
        ReflectionTestUtils.setField(perfilMentorA, "id", 101L);
        perfilMentorA.setUsuario(usuarioMentorA);
        perfilMentorA.setStatus(StatusMentor.APROVADO);

        // Mentorado A
        usuarioMentoradoA = new Usuario();
        ReflectionTestUtils.setField(usuarioMentoradoA, "id", 10L);
        usuarioMentoradoA.setEmail("mentoradoA@teste.com");
        usuarioMentoradoA.setNome("Mentorado A");

        // Vínculo 1
        vinculo1 = new VinculoMentoria();
        ReflectionTestUtils.setField(vinculo1, "id", 1001L);
        vinculo1.setMentor(perfilMentorA);
        vinculo1.setMentorado(usuarioMentoradoA);
        vinculo1.setStatus(StatusVinculoMentoria.ATIVO);
        vinculo1.setLinkReuniao("https://meet.google.com/sala-1");

        // Mentor B
        usuarioMentorB = new Usuario();
        ReflectionTestUtils.setField(usuarioMentorB, "id", 2L);
        usuarioMentorB.setEmail("mentorB@teste.com");
        usuarioMentorB.setNome("Mentor B");

        perfilMentorB = new PerfilMentor();
        ReflectionTestUtils.setField(perfilMentorB, "id", 102L);
        perfilMentorB.setUsuario(usuarioMentorB);
        perfilMentorB.setStatus(StatusMentor.APROVADO);

        // Mentorado B
        usuarioMentoradoB = new Usuario();
        ReflectionTestUtils.setField(usuarioMentoradoB, "id", 20L);
        usuarioMentoradoB.setEmail("mentoradoB@teste.com");
        usuarioMentoradoB.setNome("Mentorado B");

        // Vínculo 2
        vinculo2 = new VinculoMentoria();
        ReflectionTestUtils.setField(vinculo2, "id", 1002L);
        vinculo2.setMentor(perfilMentorB);
        vinculo2.setMentorado(usuarioMentoradoB);
        vinculo2.setStatus(StatusVinculoMentoria.ATIVO);
        vinculo2.setLinkReuniao("https://meet.google.com/sala-2");

        // Invasor
        usuarioInvasor = new Usuario();
        ReflectionTestUtils.setField(usuarioInvasor, "id", 999L);
        usuarioInvasor.setEmail("invasor@teste.com");
        usuarioInvasor.setNome("Invasor");

        when(vinculoMentoriaRepository.findById(1001L)).thenReturn(Optional.of(vinculo1));
        when(vinculoMentoriaRepository.findById(1002L)).thenReturn(Optional.of(vinculo2));

        when(usuarioRepository.findByEmail("mentorA@teste.com")).thenReturn(Optional.of(usuarioMentorA));
        when(usuarioRepository.findByEmail("mentoradoA@teste.com")).thenReturn(Optional.of(usuarioMentoradoA));
        when(usuarioRepository.findByEmail("mentorB@teste.com")).thenReturn(Optional.of(usuarioMentorB));
        when(usuarioRepository.findByEmail("mentoradoB@teste.com")).thenReturn(Optional.of(usuarioMentoradoB));
        when(usuarioRepository.findByEmail("invasor@teste.com")).thenReturn(Optional.of(usuarioInvasor));
    }

    @Test
    @DisplayName("IDOR Chat: Mentor B ou Invasor não podem ler mensagens do Vínculo 1")
    void idorChatLeituraNegada() {
        // Mentor B tenta ler mensagens do vínculo entre Mentor A e Mentorado A
        ResponseStatusException exMentorB = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.listarMensagens(1001L, "mentorB@teste.com"));
        assertEquals(403, exMentorB.getStatusCode().value());

        // Mentorado B tenta ler mensagens do vínculo entre Mentor A e Mentorado A
        ResponseStatusException exMentoradoB = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.listarMensagens(1001L, "mentoradoB@teste.com"));
        assertEquals(403, exMentoradoB.getStatusCode().value());

        // Invasor qualquer tenta ler mensagens do vínculo 1
        ResponseStatusException exInvasor = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.listarMensagens(1001L, "invasor@teste.com"));
        assertEquals(403, exInvasor.getStatusCode().value());
    }

    @Test
    @DisplayName("IDOR Chat: Mentor B ou Invasor não podem enviar mensagens para o Vínculo 1")
    void idorChatEnvioNegado() {
        EnviarMensagemMentoriaDTO dto = new EnviarMensagemMentoriaDTO("Mensagem maliciosa");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.enviarMensagem(1001L, dto, "mentorB@teste.com"));
        assertEquals(403, ex.getStatusCode().value());

        verify(mensagemMentoriaRepository, never()).save(any());
    }

    @Test
    @DisplayName("IDOR Reuniões: Invasor não pode listar ou criar reuniões em vínculo alheio")
    void idorReunioesNegadas() {
        // Leitura negada
        ResponseStatusException exListar = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.listarReunioes(1001L, "invasor@teste.com"));
        assertEquals(403, exListar.getStatusCode().value());

        // Criação negada
        CriarReuniaoMentoriaDTO dto = new CriarReuniaoMentoriaDTO();
        dto.setTitulo("Reunião Falsa");
        dto.setDataHora(LocalDateTime.now().plusDays(1));

        ResponseStatusException exCriar = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.criarReuniao(1001L, dto, "invasor@teste.com"));
        assertEquals(403, exCriar.getStatusCode().value());
    }

    @Test
    @DisplayName("IDOR Reuniões: Alterar status de reunião de outro vínculo é proibido (403)")
    void idorReuniaoAlterarStatusNegado() {
        ReuniaoMentoria r = new ReuniaoMentoria();
        ReflectionTestUtils.setField(r, "id", 555L);
        r.setVinculo(vinculo1);
        r.setStatus(StatusReuniaoMentoria.AGENDADA);

        when(reuniaoMentoriaRepository.findById(555L)).thenReturn(Optional.of(r));

        AtualizarStatusReuniaoDTO dto = new AtualizarStatusReuniaoDTO(StatusReuniaoMentoria.CANCELADA);

        // Mentor B tenta cancelar reunião do Mentor A
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.atualizarStatusReuniao(555L, dto, "mentorB@teste.com"));
        assertEquals(403, ex.getStatusCode().value());
    }

    @Test
    @DisplayName("IDOR Orientações: Criação por quem não é o mentor responsável é proibida")
    void idorOrientacaoCriacaoRestrita() {
        CriarOrientacaoMentoriaDTO dto = new CriarOrientacaoMentoriaDTO();
        dto.setTitulo("Orientação de Prova");
        dto.setConteudo("Conteúdo detalhado");

        // Mentorado A tentando criar orientação em seu próprio vínculo -> 403
        ResponseStatusException exMentorado = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.criarOrientacao(1001L, dto, "mentoradoA@teste.com"));
        assertEquals(403, exMentorado.getStatusCode().value());

        // Mentor B tentando criar orientação no vínculo do Mentor A -> 403
        ResponseStatusException exMentorB = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.criarOrientacao(1001L, dto, "mentorB@teste.com"));
        assertEquals(403, exMentorB.getStatusCode().value());
    }

    @Test
    @DisplayName("IDOR Orientações: Mentor não pode associar objetivo de terceiro na orientação")
    void idorOrientacaoObjetivoDeTerceiro() {
        // Objetivo pertence ao Mentorado B (ID 20)
        Objetivo objMentoradoB = new Objetivo();
        ReflectionTestUtils.setField(objMentoradoB, "id", 777L);
        ReflectionTestUtils.setField(objMentoradoB, "usuario", usuarioMentoradoB);

        when(objetivoRepository.findById(777L)).thenReturn(Optional.of(objMentoradoB));

        // Mentor A tenta associar o objetivo 777 (do Mentorado B) na orientação do Vínculo 1 (Mentorado A)
        CriarOrientacaoMentoriaDTO dto = new CriarOrientacaoMentoriaDTO();
        dto.setTitulo("Foco no teste");
        dto.setConteudo("Conteúdo");
        dto.setObjetivoId(777L);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.criarOrientacao(1001L, dto, "mentorA@teste.com"));
        assertEquals(400, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("O objetivo vinculado deve pertencer ao mentorado"));
    }

    @Test
    @DisplayName("IDOR Acompanhamento: Mentor A não pode ver objetivos do Mentorado B (sem vínculo ativo)")
    void idorAcompanhamentoObjetivosMentoradosOutros() {
        when(usuarioRepository.findById(20L)).thenReturn(Optional.of(usuarioMentoradoB));

        // Mentor A só tem vínculo com Mentorado A
        when(vinculoMentoriaRepository.findByMentorUsuarioEmailAndStatusOrderByIniciadoEmDesc("mentorA@teste.com", StatusVinculoMentoria.ATIVO))
                .thenReturn(List.of(vinculo1));

        // Mentor A tenta espiar os objetivos do Mentorado B (ID 20)
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.listarObjetivosMentorado(20L, "mentorA@teste.com"));
        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("você não possui vínculo ativo"));

        verify(mapaArvoreService, never()).listar(any());
    }
}
