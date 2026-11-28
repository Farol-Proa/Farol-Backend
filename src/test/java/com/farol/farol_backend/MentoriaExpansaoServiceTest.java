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

class MentoriaExpansaoServiceTest {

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

    private Usuario mentoradoUser;
    private Usuario mentorUser;
    private PerfilMentor perfilMentor;
    private VinculoMentoria vinculo;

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

        mentoradoUser = new Usuario();
        ReflectionTestUtils.setField(mentoradoUser, "id", 10L);
        mentoradoUser.setNome("Mentorado da Silva");
        mentoradoUser.setEmail("mentorado@teste.com");

        mentorUser = new Usuario();
        ReflectionTestUtils.setField(mentorUser, "id", 20L);
        mentorUser.setNome("Mentor Expert");
        mentorUser.setEmail("mentor@teste.com");

        perfilMentor = new PerfilMentor();
        ReflectionTestUtils.setField(perfilMentor, "id", 5L);
        perfilMentor.setUsuario(mentorUser);
        perfilMentor.setCargo("Tech Lead");
        perfilMentor.setArea("Tecnologia");
        perfilMentor.setLinkReuniaoPadrao("https://meet.google.com/padrao-mentor");
        perfilMentor.setStatus(StatusMentor.APROVADO);

        vinculo = new VinculoMentoria();
        ReflectionTestUtils.setField(vinculo, "id", 1L);
        vinculo.setMentorado(mentoradoUser);
        vinculo.setMentor(perfilMentor);
        vinculo.setLinkReuniao("https://meet.google.com/vinculo-reuniao");
        vinculo.setStatus(StatusVinculoMentoria.ATIVO);

        when(vinculoMentoriaRepository.findById(1L)).thenReturn(Optional.of(vinculo));
        when(usuarioRepository.findByEmail("mentorado@teste.com")).thenReturn(Optional.of(mentoradoUser));
        when(usuarioRepository.findByEmail("mentor@teste.com")).thenReturn(Optional.of(mentorUser));
    }

    @Test
    @DisplayName("Validar acesso ao vínculo: mentor e mentorado são autorizados, terceiro é proibido (403)")
    void validarAcessoAoVinculo() {
        assertDoesNotThrow(() -> mentoriaService.validarAcessoVinculo(1L, "mentorado@teste.com"));
        assertDoesNotThrow(() -> mentoriaService.validarAcessoVinculo(1L, "mentor@teste.com"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.validarAcessoVinculo(1L, "estranho@teste.com"));
        assertEquals(403, ex.getStatusCode().value());
    }

    @Test
    @DisplayName("Enviar mensagem: mentorado envia para mentor com sucesso")
    void enviarMensagemMentoradoParaMentor() {
        EnviarMensagemMentoriaDTO dto = new EnviarMensagemMentoriaDTO("Olá mentor, estou com dúvidas na ilha 2.");

        when(mensagemMentoriaRepository.save(any(MensagemMentoria.class))).thenAnswer(inv -> {
            MensagemMentoria m = inv.getArgument(0);
            return m;
        });

        MensagemMentoriaDTO resultado = mentoriaService.enviarMensagem(1L, dto, "mentorado@teste.com");

        assertNotNull(resultado);
        assertEquals("Olá mentor, estou com dúvidas na ilha 2.", resultado.getConteudo());
        assertEquals("Mentorado da Silva", resultado.getRemetenteNome());
        assertEquals("Mentor Expert", resultado.getDestinatarioNome());
        verify(mensagemMentoriaRepository, times(1)).save(any(MensagemMentoria.class));
    }

    @Test
    @DisplayName("Listar mensagens: marca mensagens recebidas como lidas e retorna a lista")
    void listarMensagens() {
        MensagemMentoria m1 = new MensagemMentoria(vinculo, mentorUser, mentoradoUser, "Bem-vindo à mentoria!");
        when(mensagemMentoriaRepository.findByVinculoIdOrderByCriadoEmAsc(1L)).thenReturn(List.of(m1));

        List<MensagemMentoriaDTO> mensagens = mentoriaService.listarMensagens(1L, "mentorado@teste.com");

        assertEquals(1, mensagens.size());
        assertEquals("Bem-vindo à mentoria!", mensagens.get(0).getConteudo());
        verify(mensagemMentoriaRepository, times(1)).marcarMensagensRecebidasComoLidas(1L, 10L);
    }

    @Test
    @DisplayName("Agendar reunião: herda link padrão do vínculo caso não informado no DTO")
    void agendarReuniao() {
        CriarReuniaoMentoriaDTO dto = new CriarReuniaoMentoriaDTO();
        dto.setTitulo("Alinhamento Inicial");
        dto.setDataHora(LocalDateTime.now().plusDays(2));
        dto.setDuracaoMinutos(45);

        when(reuniaoMentoriaRepository.save(any(ReuniaoMentoria.class))).thenAnswer(inv -> {
            ReuniaoMentoria r = inv.getArgument(0);
            return r;
        });

        ReuniaoMentoriaDTO resultado = mentoriaService.criarReuniao(1L, dto, "mentor@teste.com");

        assertNotNull(resultado);
        assertEquals("Alinhamento Inicial", resultado.getTitulo());
        assertEquals("https://meet.google.com/vinculo-reuniao", resultado.getLinkReuniao());
        assertEquals(StatusReuniaoMentoria.AGENDADA, resultado.getStatus());
    }

    @Test
    @DisplayName("Criar orientação: mentor pode criar; mentorado não pode (403)")
    void criarOrientacaoApenasMentor() {
        CriarOrientacaoMentoriaDTO dto = new CriarOrientacaoMentoriaDTO();
        dto.setTitulo("Foco nos fundamentos de Spring");
        dto.setConteudo("Pratique a injeção de dependências e crie um projeto pequeno.");
        dto.setRecomendacoes("Subir no GitHub e enviar o link no chat.");
        dto.setPrazo(LocalDate.now().plusWeeks(1));

        when(orientacaoMentoriaRepository.save(any(OrientacaoMentoria.class))).thenAnswer(inv -> inv.getArgument(0));

        // Mentorado tentando criar orientação -> 403 Forbidden
        ResponseStatusException exMentorado = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.criarOrientacao(1L, dto, "mentorado@teste.com"));
        assertEquals(403, exMentorado.getStatusCode().value());

        // Mentor criando orientação -> Sucesso
        OrientacaoMentoriaDTO resultado = mentoriaService.criarOrientacao(1L, dto, "mentor@teste.com");
        assertNotNull(resultado);
        assertEquals("Foco nos fundamentos de Spring", resultado.getTitulo());
        assertEquals(StatusOrientacaoMentoria.PENDENTE, resultado.getStatus());
    }

    @Test
    @DisplayName("Acompanhamento do mentorado: mentor acessa objetivos reais se vínculo for ativo; caso contrário 403")
    void acompanhamentoObjetivosMentorado() {
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(mentoradoUser));
        when(vinculoMentoriaRepository.findByMentorUsuarioEmailAndStatusOrderByIniciadoEmDesc("mentor@teste.com", StatusVinculoMentoria.ATIVO))
                .thenReturn(List.of(vinculo));

        MapaArvoreDTO mockMapa = new MapaArvoreDTO(
                100L,
                "Aprender Backend Java",
                "Objetivo de carreira",
                "EM_ANDAMENTO",
                LocalDate.now().plusMonths(3),
                "ALTA",
                List.of(),
                List.of()
        );

        when(mapaArvoreService.listar("mentorado@teste.com")).thenReturn(List.of(mockMapa));

        // Mentor com vínculo ativo -> retorna mapa do mentorado
        List<MapaArvoreDTO> arvore = mentoriaService.listarObjetivosMentorado(10L, "mentor@teste.com");
        assertNotNull(arvore);
        assertEquals(1, arvore.size());
        assertEquals("Aprender Backend Java", arvore.get(0).titulo());

        // Mentor sem vínculo com mentorado ID 99 -> 403
        when(usuarioRepository.findById(99L)).thenReturn(Optional.of(new Usuario()));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.listarObjetivosMentorado(99L, "mentor@teste.com"));
        assertEquals(403, ex.getStatusCode().value());
    }
}
