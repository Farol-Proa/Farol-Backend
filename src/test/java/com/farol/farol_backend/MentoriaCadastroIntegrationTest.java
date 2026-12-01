package com.farol.farol_backend;

import com.farol.farol_backend.dto.CadastroMentorDTO;
import com.farol.farol_backend.model.StatusMentor;
import com.farol.farol_backend.model.StatusUsuario;
import com.farol.farol_backend.model.StatusVinculoMentoria;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.PerfilMentorRepository;
import com.farol.farol_backend.repository.TokenAprovacaoMentorRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.repository.VinculoMentoriaRepository;
import com.farol.farol_backend.security.JwtService;
import com.farol.farol_backend.service.MentoriaService;
import com.farol.farol_backend.service.email.EmailService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MentoriaCadastroIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MentoriaService mentoriaService;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private PerfilMentorRepository perfis;
    @Autowired private TokenAprovacaoMentorRepository tokens;
    @Autowired private VinculoMentoriaRepository vinculos;
    @Autowired private JwtService jwtService;
    @MockitoBean private EmailService emailService;

    private final List<Long> contasDeTeste = new ArrayList<>();

    @AfterEach
    void limparContasDeTeste() {
        contasDeTeste.forEach(id -> vinculos.findByMentoradoIdAndStatus(id, StatusVinculoMentoria.ATIVO)
                .ifPresent(vinculos::delete));
        contasDeTeste.forEach(usuarios::deleteById);
    }

    private Usuario criarConta() {
        Usuario conta = new Usuario();
        conta.setNome("Conta normal");
        conta.setEmail("mentor-" + UUID.randomUUID() + "@farol.local");
        conta.setSenhaHash("hash-inutilizado-em-teste");
        conta.setDataNascimento(LocalDate.of(1990, 1, 1));
        conta.setStatus(StatusUsuario.ATIVO);
        conta.setEmailVerificado(true);
        conta.setCriadoEm(LocalDateTime.now());
        conta.setAtualizadoEm(LocalDateTime.now());
        Usuario salvo = usuarios.save(conta);
        contasDeTeste.add(salvo.getId());
        return salvo;
    }

    private CadastroMentorDTO candidatura() {
        CadastroMentorDTO dados = new CadastroMentorDTO();
        dados.setLinkedin("https://linkedin.com/in/candidato");
        dados.setCargo("Tech Lead");
        dados.setArea("Engenharia de Software");
        dados.setHabilidades(List.of("Java", "Spring Boot"));
        dados.setBio("Profissional com experiência em desenvolvimento.");
        dados.setDisponibilidade(List.of("Noite"));
        dados.setLinkReuniaoPadrao("https://meet.google.com/farol-mentor-test");
        return dados;
    }

    @Test
    void cadastroExigeLogin() throws Exception {
        mockMvc.perform(post("/api/mentoria/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(candidatura())))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(emailService);
    }

    @Test
    void usaContaNormalEnviaUmaAnaliseEBloqueiaReenvio() throws Exception {
        Usuario conta = criarConta();
        String jwt = "Bearer " + jwtService.gerarToken(conta);
        String dados = objectMapper.writeValueAsString(candidatura());

        mockMvc.perform(post("/api/mentoria/cadastro").header("Authorization", jwt)
                        .contentType(MediaType.APPLICATION_JSON).content(dados))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Conta normal"))
                .andExpect(jsonPath("$.email").value(conta.getEmail()))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.analiseEnviada").value(true));
        mockMvc.perform(get("/api/mentoria/perfil-atual").header("Authorization", jwt))
                .andExpect(status().isOk()).andExpect(jsonPath("$.analiseEnviada").value(true));
        mockMvc.perform(post("/api/mentoria/cadastro").header("Authorization", jwt)
                        .contentType(MediaType.APPLICATION_JSON).content(dados))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/mentoria/solicitar-analise").header("Authorization", jwt))
                .andExpect(status().isConflict());

        var perfil = perfis.findByUsuarioId(conta.getId()).orElseThrow();
        assertEquals(2, tokens.findByMentorIdAndUsadoEmIsNull(perfil.getId()).size());
        verify(emailService).enviarNotificacaoNovoMentorAdmin(anyString(), any(), anyString(), anyString());
        verifyNoMoreInteractions(emailService);
    }

    @Test
    void doisEnviosConcorrentesCriamUmaUnicaCandidatura() throws Exception {
        Usuario conta = criarConta();
        String jwt = "Bearer " + jwtService.gerarToken(conta);
        String dados = objectMapper.writeValueAsString(candidatura());
        var largada = new CountDownLatch(1);

        java.util.concurrent.Callable<Integer> enviar = () -> {
            largada.await(5, TimeUnit.SECONDS);
            return mockMvc.perform(post("/api/mentoria/cadastro").header("Authorization", jwt)
                            .contentType(MediaType.APPLICATION_JSON).content(dados))
                    .andReturn().getResponse().getStatus();
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var primeiro = executor.submit(enviar);
            var segundo = executor.submit(enviar);
            largada.countDown();
            var codigos = List.of(primeiro.get(20, TimeUnit.SECONDS), segundo.get(20, TimeUnit.SECONDS));
            assertEquals(List.of(201, 409), codigos.stream().sorted().toList());
        }
        verify(emailService).enviarNotificacaoNovoMentorAdmin(anyString(), any(), anyString(), anyString());
    }

    @Test
    void falhaDeSmtpReverteSoACandidatura() {
        Usuario conta = criarConta();
        doThrow(new IllegalStateException("SMTP indisponível")).when(emailService)
                .enviarNotificacaoNovoMentorAdmin(anyString(), any(), anyString(), anyString());

        assertThrows(IllegalStateException.class, () -> mentoriaService.cadastrarMentor(candidatura(), conta.getEmail()));

        assertTrue(usuarios.existsById(conta.getId()));
        assertTrue(perfis.findByUsuarioId(conta.getId()).isEmpty());
    }

    @Test
    void mesmaContaPodeOrientarUmAlunoEReceberOrientacaoDeOutroMentor() throws Exception {
        Usuario mentorEAluno = criarConta();
        Usuario mentorExperiente = criarConta();
        Usuario aluno = criarConta();
        Long perfilDuplo = aprovarPerfil(mentorEAluno);
        Long perfilExperiente = aprovarPerfil(mentorExperiente);

        String sessaoDupla = "Bearer " + jwtService.gerarToken(mentorEAluno);
        long pedidoComoAluno = pedirMentoria(sessaoDupla, perfilExperiente);
        aceitarMentoria("Bearer " + jwtService.gerarToken(mentorExperiente), pedidoComoAluno);

        long pedidoRecebido = pedirMentoria("Bearer " + jwtService.gerarToken(aluno), perfilDuplo);
        aceitarMentoria(sessaoDupla, pedidoRecebido);

        mockMvc.perform(get("/api/mentoria/meu-vinculo").header("Authorization", sessaoDupla))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mentorId").value(perfilExperiente));
        mockMvc.perform(get("/api/mentoria/mentor/mentorados").header("Authorization", sessaoDupla))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].mentoradoId").value(aluno.getId()));
    }

    private Long aprovarPerfil(Usuario usuario) {
        mentoriaService.cadastrarMentor(candidatura(), usuario.getEmail());
        var perfil = perfis.findByUsuarioId(usuario.getId()).orElseThrow();
        perfil.setStatus(StatusMentor.APROVADO);
        return perfis.save(perfil).getId();
    }

    private long pedirMentoria(String sessao, Long mentorId) throws Exception {
        String resposta = mockMvc.perform(post("/api/mentoria/solicitacoes").header("Authorization", sessao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mentorId", mentorId, "objetivo", "Aprender outra área"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }

    private void aceitarMentoria(String sessao, long id) throws Exception {
        mockMvc.perform(post("/api/mentoria/mentor/solicitacoes/{id}/responder", id).header("Authorization", sessao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"aceitar":true,"linkReuniao":"https://meet.google.com/farol-mentor-test"}
                                """))
                .andExpect(status().isOk());
    }
}
