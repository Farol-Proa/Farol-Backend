package com.farol.farol_backend;

import com.farol.farol_backend.dto.CadastroMentorDTO;
import com.farol.farol_backend.dto.PerfilMentorRespostaDTO;
import com.farol.farol_backend.model.SecurityToken;
import com.farol.farol_backend.model.SecurityTokenTipo;
import com.farol.farol_backend.model.StatusMentor;
import com.farol.farol_backend.model.StatusUsuario;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.PerfilMentorRepository;
import com.farol.farol_backend.repository.SecurityTokenRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.security.JwtService;
import com.farol.farol_backend.service.MentoriaService;
import com.farol.farol_backend.service.email.EmailService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MentoriaCadastroIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MentoriaService mentoriaService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PerfilMentorRepository perfilMentorRepository;

    @Autowired
    private SecurityTokenRepository tokenRepository;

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
        for (String email : emailsParaLimpeza) {
            usuarioRepository.findByEmailIgnoreCase(email).ifPresent(u -> {
                usuarioRepository.delete(u);
            });
        }
        emailsParaLimpeza.clear();
    }

    @Test
    @DisplayName("1, 2, 3 e 6: Cadastrar novo mentor gera token, persiste no banco e envia e-mail sem erro de 'No active transaction'")
    void cadastrarNovoMentorComSucesso_GeraTokenPersisteEEnviaEmailSemErroTransacao() throws Exception {
        String email = "novo-mentor-" + System.nanoTime() + "@teste.com";
        emailsParaLimpeza.add(email);

        CadastroMentorDTO dto = new CadastroMentorDTO();
        dto.setNome("Mentor Sucesso Teste");
        dto.setEmail(email);
        dto.setSenha("SenhaForte2026!");
        dto.setDataNascimento(LocalDate.of(1992, 5, 20));
        dto.setLinkedin("https://linkedin.com/in/mentorsucesso");
        dto.setCargo("Tech Lead");
        dto.setArea("Engenharia de Software");
        dto.setHabilidades(List.of("Java", "Spring Boot", "MySQL"));
        dto.setBio("Profissional experiente em arquitetura distribuída.");
        dto.setDisponibilidade(List.of("Terça 19h", "Quinta 20h"));
        dto.setLinkReuniaoPadrao("https://meet.google.com/farol-mentor-test");

        // Executa a chamada HTTP real ao endpoint
        mockMvc.perform(post("/api/mentoria/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email.toLowerCase()))
                .andExpect(jsonPath("$.nome").value("Mentor Sucesso Teste"))
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        // 1. Validar que o usuário foi persistido no banco com dados corretos
        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmailIgnoreCase(email);
        assertTrue(usuarioOpt.isPresent(), "O usuário deveria ter sido salvo no banco");
        Usuario usuario = usuarioOpt.get();
        assertEquals(StatusUsuario.ATIVO, usuario.getStatus());
        assertFalse(usuario.isEmailVerificado(), "Novo mentor deve iniciar com emailVerificado = false");
        assertTrue(passwordEncoder.matches("SenhaForte2026!", usuario.getSenhaHash()));

        // 2. Validar que o perfil de mentor foi persistido
        assertTrue(perfilMentorRepository.existsByUsuario(usuario), "Perfil de mentor deve existir no banco");
        var perfil = perfilMentorRepository.findByUsuarioEmail(email).orElseThrow();
        assertEquals(StatusMentor.PENDENTE, perfil.getStatus());
        assertEquals("Tech Lead", perfil.getCargo());

        // 3. Validar geração e persistência do código de verificação na tabela tokens_seguranca
        Optional<SecurityToken> tokenOpt = tokenRepository.findFirstByUsuarioIdAndTipoOrderByCriadoEmDesc(
                usuario.getId(), SecurityTokenTipo.VERIFICACAO_EMAIL);
        assertTrue(tokenOpt.isPresent(), "Token de segurança de verificação de e-mail DEVE estar persistido no banco");
        SecurityToken token = tokenOpt.get();
        assertNotNull(token.getTokenHash(), "Hash HMAC do token não pode ser nulo");
        assertFalse(token.getTokenHash().isBlank(), "Hash HMAC do token não pode ser vazio");
        assertNull(token.getUsadoEm(), "Token recém-criado não pode estar usado");
        assertTrue(token.getExpiraEm().isAfter(LocalDateTime.now()), "Token deve ter validade futura");

        // 4. Validar envio do código de verificação via EmailService
        ArgumentCaptor<String> emailCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> nomeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> codigoCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Integer> validadeCaptor = ArgumentCaptor.forClass(Integer.class);

        verify(emailService, times(1)).enviarCodigoVerificacao(
                emailCaptor.capture(),
                nomeCaptor.capture(),
                codigoCaptor.capture(),
                validadeCaptor.capture()
        );

        assertEquals(email.toLowerCase(), emailCaptor.getValue());
        assertEquals("Mentor Sucesso Teste", nomeCaptor.getValue());
        assertTrue(codigoCaptor.getValue().matches("^\\d{6}$"), "Código enviado deve ter exatamente 6 dígitos");
        assertEquals(10, validadeCaptor.getValue());
    }

    @Test
    @DisplayName("4 e 5: Quando o envio de e-mail falha, o cadastro sofre rollback transacional e não deixa estado inconsistente")
    void cadastrarNovoMentor_FalhaEnvioEmail_RealizaRollbackTransacionalCompleto() {
        String email = "mentor-falha-" + System.nanoTime() + "@teste.com";
        emailsParaLimpeza.add(email);

        CadastroMentorDTO dto = new CadastroMentorDTO();
        dto.setNome("Mentor Falha Email");
        dto.setEmail(email);
        dto.setSenha("SenhaForte2026!");
        dto.setDataNascimento(LocalDate.of(1995, 3, 15));
        dto.setLinkedin("https://linkedin.com/in/mentorfalha");
        dto.setCargo("Arquiteto");
        dto.setArea("Cloud");
        dto.setHabilidades(List.of("AWS", "Kubernetes"));
        dto.setBio("Bio teste");
        dto.setDisponibilidade(List.of("Sábado 10h"));
        dto.setLinkReuniaoPadrao("https://meet.google.com/falha");

        // Simula falha no serviço de e-mail
        doThrow(new IllegalStateException("Servidor SMTP temporariamente indisponível"))
                .when(emailService).enviarCodigoVerificacao(anyString(), anyString(), anyString(), anyInt());

        // A exceção deve ser propagada
        assertThrows(IllegalStateException.class, () -> mentoriaService.cadastrarMentor(dto, null));

        // Valida que houve rollback transacional completo: NADA foi persistido no banco
        Optional<Usuario> usuarioOpt = usuarioRepository.findByEmailIgnoreCase(email);
        assertTrue(usuarioOpt.isEmpty(), "Rollback: Usuário NÃO deve existir no banco quando o envio de email falha");

        var perfilOpt = perfilMentorRepository.findByUsuarioEmail(email);
        assertTrue(perfilOpt.isEmpty(), "Rollback: Perfil de mentor NÃO deve existir no banco quando o envio de email falha");
    }

    @Test
    @DisplayName("Cadastrar mentor com usuário autenticado associa ao existente e não envia código de verificação")
    void cadastrarMentorComUsuarioAutenticado_NaoGeraTokenEAssociaAoUsuarioExistente() throws Exception {
        String email = "mentor-existente-" + System.nanoTime() + "@teste.com";
        emailsParaLimpeza.add(email);

        Usuario usuarioExistente = new Usuario();
        usuarioExistente.setNome("Usuário Já Cadastrado");
        usuarioExistente.setEmail(email);
        usuarioExistente.setSenhaHash(passwordEncoder.encode("SenhaForte2026!"));
        usuarioExistente.setDataNascimento(LocalDate.of(1988, 10, 10));
        usuarioExistente.setStatus(StatusUsuario.ATIVO);
        usuarioExistente.setEmailVerificado(true);
        usuarioExistente.setCriadoEm(LocalDateTime.now());
        usuarioExistente.setAtualizadoEm(LocalDateTime.now());
        Usuario salvo = usuarioRepository.save(usuarioExistente);

        String jwt = jwtService.gerarToken(salvo);

        CadastroMentorDTO dto = new CadastroMentorDTO();
        dto.setLinkedin("https://linkedin.com/in/mentorexistente");
        dto.setCargo("Diretor de TI");
        dto.setArea("Gestão");
        dto.setHabilidades(List.of("Liderança", "Agile"));
        dto.setBio("Bio do diretor");
        dto.setDisponibilidade(List.of("Segunda 18h"));
        dto.setLinkReuniaoPadrao("https://meet.google.com/diretor");

        mockMvc.perform(post("/api/mentoria/cadastro")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        // Garante que o emailService NÃO foi chamado
        verify(emailService, never()).enviarCodigoVerificacao(anyString(), anyString(), anyString(), anyInt());

        // Garante que nenhum token foi criado para o usuário já verificado
        Optional<SecurityToken> token = tokenRepository.findFirstByUsuarioIdAndTipoOrderByCriadoEmDesc(
                salvo.getId(), SecurityTokenTipo.VERIFICACAO_EMAIL);
        assertTrue(token.isEmpty(), "Usuário já verificado não deve receber token de confirmação");
    }
}
