package com.farol.farol_backend;

import com.farol.farol_backend.dto.*;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.security.JwtService;
import com.farol.farol_backend.service.email.EmailService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MentoriaFluxoCompletoHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PerfilMentorRepository perfilMentorRepository;

    @Autowired
    private SolicitacaoMentoriaRepository solicitacaoMentoriaRepository;

    @Autowired
    private VinculoMentoriaRepository vinculoMentoriaRepository;

    @Autowired
    private MensagemMentoriaRepository mensagemMentoriaRepository;

    @Autowired
    private ReuniaoMentoriaRepository reuniaoMentoriaRepository;

    @Autowired
    private OrientacaoMentoriaRepository orientacaoMentoriaRepository;

    @Autowired
    private ObjetivoRepository objetivoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private EmailService emailService;

    private final List<String> emailsParaLimpeza = new ArrayList<>();

    @BeforeEach
    void setUp() {
        reset(emailService);
    }

    @AfterEach
    void tearDown() {
        orientacaoMentoriaRepository.deleteAll();
        reuniaoMentoriaRepository.deleteAll();
        mensagemMentoriaRepository.deleteAll();
        vinculoMentoriaRepository.deleteAll();
        solicitacaoMentoriaRepository.deleteAll();
        objetivoRepository.deleteAll();
        for (String email : emailsParaLimpeza) {
            usuarioRepository.findByEmailIgnoreCase(email).ifPresent(u -> {
                perfilMentorRepository.findByUsuario(u).ifPresent(perfilMentorRepository::delete);
                usuarioRepository.delete(u);
            });
        }
        emailsParaLimpeza.clear();
    }

    private Usuario criarUsuario(String nome, String email) {
        emailsParaLimpeza.add(email);
        Usuario u = new Usuario();
        u.setNome(nome);
        u.setEmail(email);
        u.setSenhaHash(passwordEncoder.encode("SenhaForte123!"));
        u.setDataNascimento(LocalDate.of(1995, 1, 1));
        u.setStatus(StatusUsuario.ATIVO);
        u.setEmailVerificado(true);
        u.setCriadoEm(LocalDateTime.now());
        u.setAtualizadoEm(LocalDateTime.now());
        return usuarioRepository.save(u);
    }

    private PerfilMentor criarMentor(Usuario usuario, StatusMentor status) {
        PerfilMentor p = new PerfilMentor();
        p.setUsuario(usuario);
        p.setCargo("Senior Developer");
        p.setArea("Tecnologia");
        p.setLinkedin("https://linkedin.com/in/" + usuario.getNome().replace(" ", ""));
        p.setHabilidades("Java, Spring, MySQL");
        p.setBio("Mentor experiente para testes.");
        p.setDisponibilidade("Segunda e Quarta 19h");
        p.setLinkReuniaoPadrao("https://meet.google.com/test-room");
        p.setStatus(status);
        return perfilMentorRepository.save(p);
    }

    private VinculoMentoria criarVinculoHelper(PerfilMentor mentor, Usuario mentorado) {
        SolicitacaoMentoria sol = new SolicitacaoMentoria();
        sol.setMentor(mentor);
        sol.setMentorado(mentorado);
        sol.setObjetivo("Objetivo do vínculo de teste");
        sol.setStatus(StatusSolicitacaoMentoria.ACEITA);
        sol.setRespondidoEm(LocalDateTime.now());
        sol = solicitacaoMentoriaRepository.save(sol);

        VinculoMentoria v = new VinculoMentoria();
        v.setMentor(mentor);
        v.setMentorado(mentorado);
        v.setSolicitacao(sol);
        v.setLinkReuniao("https://meet.google.com/sala-" + System.nanoTime());
        v.setStatus(StatusVinculoMentoria.ATIVO);
        return vinculoMentoriaRepository.save(v);
    }

    @Test
    @DisplayName("Etapa 3: Fluxo Completo HTTP Real de Mentoria (Solicitação, Vínculo, Chat, Reuniões, Orientações e Objetivos)")
    void fluxoCompletoMentoria_ExecutaTodosOsEndpointsComSucesso() throws Exception {
        // 1. Criar Mentor A (Aprovado) e Mentorado A
        long prefixo = System.nanoTime();
        Usuario usuarioMentorA = criarUsuario("Mentor A Teste", "mentora-" + prefixo + "@teste.com");
        PerfilMentor perfilMentorA = criarMentor(usuarioMentorA, StatusMentor.APROVADO);
        String jwtMentorA = jwtService.gerarToken(usuarioMentorA);

        Usuario usuarioMentoradoA = criarUsuario("Mentorado A Teste", "mentoradoa-" + prefixo + "@teste.com");
        String jwtMentoradoA = jwtService.gerarToken(usuarioMentoradoA);

        // 2. Mentorado A envia solicitação de mentoria para Mentor A
        SolicitacaoMentoriaDTO solDto = new SolicitacaoMentoriaDTO();
        solDto.setMentorId(perfilMentorA.getId());
        solDto.setObjetivo("Olá mentor, gostaria de orientação na minha carreira.");

        MvcResult resultSol = mockMvc.perform(post("/api/mentoria/solicitacoes")
                        .header("Authorization", "Bearer " + jwtMentoradoA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(solDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn();

        SolicitacaoMentoriaRespostaDTO solCriada = objectMapper.readValue(
                resultSol.getResponse().getContentAsString(), SolicitacaoMentoriaRespostaDTO.class);

        // 3. Mentor A lista suas solicitações recebidas
        mockMvc.perform(get("/api/mentoria/mentor/solicitacoes")
                        .header("Authorization", "Bearer " + jwtMentorA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(solCriada.getId()));

        // 4. Mentor A aceita a solicitação (cria vínculo ativo)
        ResponderSolicitacaoDTO responderDto = new ResponderSolicitacaoDTO();
        responderDto.setAceitar(true);
        responderDto.setLinkReuniao("https://meet.google.com/sala-alinhamento");

        mockMvc.perform(post("/api/mentoria/mentor/solicitacoes/" + solCriada.getId() + "/responder")
                        .header("Authorization", "Bearer " + jwtMentorA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(responderDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACEITA"));

        // 5. Mentorado A consulta seu vínculo ativo
        MvcResult resultVinculo = mockMvc.perform(get("/api/mentoria/meu-vinculo")
                        .header("Authorization", "Bearer " + jwtMentoradoA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.mentorNome").value("Mentor A Teste"))
                .andReturn();

        VinculoMentoriaRespostaDTO vinculoAtivo = objectMapper.readValue(
                resultVinculo.getResponse().getContentAsString(), VinculoMentoriaRespostaDTO.class);
        Long vinculoId = vinculoAtivo.getId();
        assertNotNull(vinculoId);

        // 6. Mentor A lista seus mentorados vinculados
        mockMvc.perform(get("/api/mentoria/mentor/mentorados")
                        .header("Authorization", "Bearer " + jwtMentorA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(vinculoId))
                .andExpect(jsonPath("$[0].mentoradoNome").value("Mentorado A Teste"));

        // 7. Chat: Mentorado A envia mensagem
        EnviarMensagemMentoriaDTO msgDto1 = new EnviarMensagemMentoriaDTO("Olá mentor! Tenho uma dúvida sobre a arquitetura.");
        mockMvc.perform(post("/api/mentoria/vinculos/" + vinculoId + "/mensagens")
                        .header("Authorization", "Bearer " + jwtMentoradoA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(msgDto1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conteudo").value("Olá mentor! Tenho uma dúvida sobre a arquitetura."))
                .andExpect(jsonPath("$.remetenteNome").value("Mentorado A Teste"));

        // 8. Chat: Mentor A lista as mensagens e responde
        mockMvc.perform(get("/api/mentoria/vinculos/" + vinculoId + "/mensagens")
                        .header("Authorization", "Bearer " + jwtMentorA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].conteudo").value("Olá mentor! Tenho uma dúvida sobre a arquitetura."))
                .andExpect(jsonPath("$[0].remetenteNome").value("Mentorado A Teste"));

        EnviarMensagemMentoriaDTO msgDto2 = new EnviarMensagemMentoriaDTO("Vamos marcar uma reunião para detalhar isso.");
        mockMvc.perform(post("/api/mentoria/vinculos/" + vinculoId + "/mensagens")
                        .header("Authorization", "Bearer " + jwtMentorA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(msgDto2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conteudo").value("Vamos marcar uma reunião para detalhar isso."))
                .andExpect(jsonPath("$.remetenteNome").value("Mentor A Teste"));

        // 9. Reunião: Mentor A agenda reunião
        CriarReuniaoMentoriaDTO reuniaoDto = new CriarReuniaoMentoriaDTO();
        reuniaoDto.setTitulo("Alinhamento Inicial de Arquitetura");
        reuniaoDto.setPauta("Discutir padrões e roadmap do Farol.");
        reuniaoDto.setDataHora(LocalDateTime.now().plusDays(2).withNano(0));
        reuniaoDto.setDuracaoMinutos(45);
        reuniaoDto.setLinkReuniao("https://meet.google.com/sala-alinhamento");

        MvcResult resultReuniao = mockMvc.perform(post("/api/mentoria/vinculos/" + vinculoId + "/reunioes")
                        .header("Authorization", "Bearer " + jwtMentorA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reuniaoDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Alinhamento Inicial de Arquitetura"))
                .andExpect(jsonPath("$.status").value("AGENDADA"))
                .andExpect(jsonPath("$.duracaoMinutos").value(45))
                .andReturn();

        ReuniaoMentoriaDTO reuniaoCriada = objectMapper.readValue(
                resultReuniao.getResponse().getContentAsString(), ReuniaoMentoriaDTO.class);
        Long reuniaoId = reuniaoCriada.getId();

        // 10. Reunião: Mentorado A lista reuniões
        mockMvc.perform(get("/api/mentoria/vinculos/" + vinculoId + "/reunioes")
                        .header("Authorization", "Bearer " + jwtMentoradoA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(reuniaoId))
                .andExpect(jsonPath("$[0].titulo").value("Alinhamento Inicial de Arquitetura"));

        // 11. Reunião: Mentor A atualiza status para REALIZADA
        AtualizarStatusReuniaoDTO stReuniaoDto = new AtualizarStatusReuniaoDTO(StatusReuniaoMentoria.REALIZADA);
        mockMvc.perform(patch("/api/mentoria/reunioes/" + reuniaoId + "/status")
                        .header("Authorization", "Bearer " + jwtMentorA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stReuniaoDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REALIZADA"));

        // 12. Objetivo do Mentorado: Criar objetivo no banco para Mentorado A
        Objetivo obj = new Objetivo();
        obj.setTitulo("Aprender Arquitetura de Microsserviços");
        obj.setDescricao("Objetivo de estudo de arquitetura");
        obj.setUsuario(usuarioMentoradoA);
        obj.setCriadoEm(LocalDateTime.now());
        obj.setAtualizadoEm(LocalDateTime.now());
        Objetivo objSalvo = objetivoRepository.save(obj);

        // 13. Orientação: Mentor A cria orientação vinculada ao objetivo
        CriarOrientacaoMentoriaDTO orientacaoDto = new CriarOrientacaoMentoriaDTO();
        orientacaoDto.setTitulo("Estudo de Caso Domain-Driven Design");
        orientacaoDto.setConteudo("Ler capítulos 1 a 4 do livro de Eric Evans.");
        orientacaoDto.setRecomendacoes("Anotar dúvidas conceituais para a próxima reunião.");
        orientacaoDto.setObjetivoId(objSalvo.getId());
        orientacaoDto.setPrazo(LocalDate.now().plusDays(14));

        MvcResult resultOri = mockMvc.perform(post("/api/mentoria/vinculos/" + vinculoId + "/orientacoes")
                        .header("Authorization", "Bearer " + jwtMentorA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orientacaoDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Estudo de Caso Domain-Driven Design"))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.objetivoId").value(objSalvo.getId()))
                .andReturn();

        OrientacaoMentoriaDTO orientacaoCriada = objectMapper.readValue(
                resultOri.getResponse().getContentAsString(), OrientacaoMentoriaDTO.class);
        Long orientacaoId = orientacaoCriada.getId();

        // 14. Orientação: Mentorado A atualiza status para EM_ANDAMENTO e depois CONCLUIDA
        AtualizarStatusOrientacaoDTO stOriDto1 = new AtualizarStatusOrientacaoDTO(StatusOrientacaoMentoria.EM_ANDAMENTO);
        mockMvc.perform(patch("/api/mentoria/orientacoes/" + orientacaoId + "/status")
                        .header("Authorization", "Bearer " + jwtMentoradoA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stOriDto1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

        AtualizarStatusOrientacaoDTO stOriDto2 = new AtualizarStatusOrientacaoDTO(StatusOrientacaoMentoria.CONCLUIDA);
        mockMvc.perform(patch("/api/mentoria/orientacoes/" + orientacaoId + "/status")
                        .header("Authorization", "Bearer " + jwtMentoradoA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stOriDto2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));

        // 15. Acompanhamento: Mentor A consulta os objetivos do Mentorado A
        mockMvc.perform(get("/api/mentoria/mentor/mentorados/" + usuarioMentoradoA.getId() + "/objetivos")
                        .header("Authorization", "Bearer " + jwtMentorA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(objSalvo.getId()))
                .andExpect(jsonPath("$[0].titulo").value("Aprender Arquitetura de Microsserviços"));
    }

    @Test
    @DisplayName("Etapa 4: Isolamento IDOR HTTP Real (Mentor B e Mentorado B não acessam recursos do Vínculo 1)")
    void isolamentoIdorHttp_RejeitaAcessosCruzadosCom403() throws Exception {
        long prefixo = System.nanoTime();

        // Vínculo 1: Mentor A + Mentorado A
        Usuario mentorA = criarUsuario("Mentor A", "mentora-idor-" + prefixo + "@teste.com");
        PerfilMentor perfilA = criarMentor(mentorA, StatusMentor.APROVADO);
        String jwtMentorA = jwtService.gerarToken(mentorA);

        Usuario mentoradoA = criarUsuario("Mentorado A", "mentoradoa-idor-" + prefixo + "@teste.com");
        String jwtMentoradoA = jwtService.gerarToken(mentoradoA);

        VinculoMentoria vinculo1 = criarVinculoHelper(perfilA, mentoradoA);

        // Vínculo 2: Mentor B + Mentorado B
        Usuario mentorB = criarUsuario("Mentor B", "mentorb-idor-" + prefixo + "@teste.com");
        PerfilMentor perfilB = criarMentor(mentorB, StatusMentor.APROVADO);
        String jwtMentorB = jwtService.gerarToken(mentorB);

        Usuario mentoradoB = criarUsuario("Mentorado B", "mentoradob-idor-" + prefixo + "@teste.com");
        String jwtMentoradoB = jwtService.gerarToken(mentoradoB);

        VinculoMentoria vinculo2 = criarVinculoHelper(perfilB, mentoradoB);

        // Cria reunião no Vínculo 1
        ReuniaoMentoria reuniao1 = new ReuniaoMentoria();
        reuniao1.setVinculo(vinculo1);
        reuniao1.setTitulo("Reunião Confidencial V1");
        reuniao1.setDataHora(LocalDateTime.now().plusDays(1));
        reuniao1.setDuracaoMinutos(30);
        reuniao1.setStatus(StatusReuniaoMentoria.AGENDADA);
        reuniao1 = reuniaoMentoriaRepository.save(reuniao1);

        // Cria orientação no Vínculo 1
        OrientacaoMentoria ori1 = new OrientacaoMentoria();
        ori1.setVinculo(vinculo1);
        ori1.setTitulo("Orientação Secreta V1");
        ori1.setConteudo("Conteúdo restrito ao Mentorado A");
        ori1.setStatus(StatusOrientacaoMentoria.PENDENTE);
        ori1 = orientacaoMentoriaRepository.save(ori1);

        // 1. CHAT IDOR: Mentor B tenta ler mensagens de Vínculo 1 -> 403
        mockMvc.perform(get("/api/mentoria/vinculos/" + vinculo1.getId() + "/mensagens")
                        .header("Authorization", "Bearer " + jwtMentorB))
                .andExpect(status().isForbidden());

        // 2. CHAT IDOR: Mentorado B tenta enviar mensagem no Vínculo 1 -> 403
        EnviarMensagemMentoriaDTO msgDto = new EnviarMensagemMentoriaDTO("Mensagem invasora");
        mockMvc.perform(post("/api/mentoria/vinculos/" + vinculo1.getId() + "/mensagens")
                        .header("Authorization", "Bearer " + jwtMentoradoB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(msgDto)))
                .andExpect(status().isForbidden());

        // 3. REUNIÕES IDOR: Mentor B tenta listar reuniões de Vínculo 1 -> 403
        mockMvc.perform(get("/api/mentoria/vinculos/" + vinculo1.getId() + "/reunioes")
                        .header("Authorization", "Bearer " + jwtMentorB))
                .andExpect(status().isForbidden());

        // 4. REUNIÕES IDOR: Mentor B tenta criar reunião no Vínculo 1 -> 403
        CriarReuniaoMentoriaDTO rDto = new CriarReuniaoMentoriaDTO();
        rDto.setTitulo("Invasão");
        rDto.setDataHora(LocalDateTime.now().plusDays(3));
        mockMvc.perform(post("/api/mentoria/vinculos/" + vinculo1.getId() + "/reunioes")
                        .header("Authorization", "Bearer " + jwtMentorB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rDto)))
                .andExpect(status().isForbidden());

        // 5. REUNIÕES IDOR: Mentorado A tenta criar reunião no seu próprio vínculo -> 403 (apenas mentor)
        mockMvc.perform(post("/api/mentoria/vinculos/" + vinculo1.getId() + "/reunioes")
                        .header("Authorization", "Bearer " + jwtMentoradoA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rDto)))
                .andExpect(status().isForbidden());

        // 6. REUNIÕES IDOR: Mentor B tenta alterar status da reunião de Mentor A -> 403
        AtualizarStatusReuniaoDTO stRDto = new AtualizarStatusReuniaoDTO(StatusReuniaoMentoria.CANCELADA);
        mockMvc.perform(patch("/api/mentoria/reunioes/" + reuniao1.getId() + "/status")
                        .header("Authorization", "Bearer " + jwtMentorB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stRDto)))
                .andExpect(status().isForbidden());

        // 7. ORIENTAÇÕES IDOR: Mentor B tenta listar orientações de Vínculo 1 -> 403
        mockMvc.perform(get("/api/mentoria/vinculos/" + vinculo1.getId() + "/orientacoes")
                        .header("Authorization", "Bearer " + jwtMentorB))
                .andExpect(status().isForbidden());

        // 8. ORIENTAÇÕES IDOR: Mentorado A tenta criar orientação -> 403 (apenas mentor)
        CriarOrientacaoMentoriaDTO oDto = new CriarOrientacaoMentoriaDTO();
        oDto.setTitulo("Auto-orientação");
        oDto.setConteudo("Não permitido");
        mockMvc.perform(post("/api/mentoria/vinculos/" + vinculo1.getId() + "/orientacoes")
                        .header("Authorization", "Bearer " + jwtMentoradoA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(oDto)))
                .andExpect(status().isForbidden());

        // 9. ORIENTAÇÕES IDOR: Mentor B tenta alterar status da orientação de Mentorado A -> 403
        AtualizarStatusOrientacaoDTO stODto = new AtualizarStatusOrientacaoDTO(StatusOrientacaoMentoria.CONCLUIDA);
        mockMvc.perform(patch("/api/mentoria/orientacoes/" + ori1.getId() + "/status")
                        .header("Authorization", "Bearer " + jwtMentorB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(stODto)))
                .andExpect(status().isForbidden());

        // 10. ACOMPANHAMENTO IDOR: Mentor B tenta espiar objetivos do Mentorado A -> 403
        mockMvc.perform(get("/api/mentoria/mentor/mentorados/" + mentoradoA.getId() + "/objetivos")
                        .header("Authorization", "Bearer " + jwtMentorB))
                .andExpect(status().isForbidden());

        // 11. ENDPOINTS PROTEGIDOS: Sem autenticação -> 401
        mockMvc.perform(get("/api/mentoria/vinculos/" + vinculo1.getId() + "/mensagens"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/mentoria/vinculos/" + vinculo1.getId() + "/reunioes"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/mentoria/vinculos/" + vinculo1.getId() + "/orientacoes"))
                .andExpect(status().isUnauthorized());
    }
}
