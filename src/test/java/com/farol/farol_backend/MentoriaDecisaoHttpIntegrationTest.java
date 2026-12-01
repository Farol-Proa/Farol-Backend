package com.farol.farol_backend;

import com.farol.farol_backend.dto.AtualizarStatusMentorDTO;
import com.farol.farol_backend.dto.ExecutarDecisaoMentorDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.PerfilMentorRepository;
import com.farol.farol_backend.repository.TokenAprovacaoMentorRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MentoriaDecisaoHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PerfilMentorRepository perfilMentorRepository;

    @Autowired
    private TokenAprovacaoMentorRepository tokenRepository;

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
            usuarioRepository.findByEmailIgnoreCase(email).ifPresent(usuarioRepository::delete);
        }
        emailsParaLimpeza.clear();
    }

    private String calcularSha256(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private PerfilMentor criarMentorPendente(String email) {
        emailsParaLimpeza.add(email);

        Usuario u = new Usuario();
        u.setNome("Candidato Teste");
        u.setEmail(email);
        u.setSenhaHash(passwordEncoder.encode("SenhaForte123!"));
        u.setDataNascimento(LocalDate.of(1991, 1, 1));
        u.setStatus(StatusUsuario.ATIVO);
        u.setEmailVerificado(true);
        u.setCriadoEm(LocalDateTime.now());
        u.setAtualizadoEm(LocalDateTime.now());
        Usuario usuarioSalvo = usuarioRepository.save(u);

        PerfilMentor p = new PerfilMentor();
        p.setUsuario(usuarioSalvo);
        p.setCargo("Software Engineer");
        p.setArea("Engenharia");
        p.setLinkedin("https://linkedin.com/in/candidato");
        p.setHabilidades("Java, Spring");
        p.setBio("Bio do candidato");
        p.setDisponibilidade("Segunda 19h");
        p.setLinkReuniaoPadrao("https://meet.google.com/test");
        p.setStatus(StatusMentor.PENDENTE);
        return perfilMentorRepository.save(p);
    }

    @Test
    @DisplayName("GET /api/mentoria/decisao-admin/detalhes é público e retorna dados do candidato quando token é válido")
    void detalhesEndpoint_PublicoEComTokenValido_Retorna200Ok() throws Exception {
        String email = "detalhes-" + System.nanoTime() + "@teste.com";
        PerfilMentor mentor = criarMentorPendente(email);

        String tokenRaw = "token-detalhes-raw-123456789";
        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                mentor, calcularSha256(tokenRaw), "APROVAR", LocalDateTime.now(), LocalDateTime.now().plusDays(7)
        );
        tokenRepository.save(token);

        // Faz requisição SEM header Authorization
        mockMvc.perform(get("/api/mentoria/decisao-admin/detalhes")
                        .param("token", tokenRaw))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.nome").value("Candidato Teste"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.cargo").value("Software Engineer"))
                .andExpect(jsonPath("$.area").value("Engenharia"))
                .andExpect(jsonPath("$.acao").value("APROVAR"))
                .andExpect(jsonPath("$.statusAtual").value("PENDENTE"));
    }

    @Test
    @DisplayName("GET /api/mentoria/decisao-admin/detalhes com token inválido retorna 400 Bad Request")
    void detalhesEndpoint_TokenInvalido_Retorna400BadRequest() throws Exception {
        mockMvc.perform(get("/api/mentoria/decisao-admin/detalhes")
                        .param("token", "token-totalmente-inexistente"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/mentoria/decisao-admin/executar processa aprovação com token válido; GET retorna 405")
    void executarEndpoint_PostAprovaMentorEGetRetorna405() throws Exception {
        String email = "executar-" + System.nanoTime() + "@teste.com";
        PerfilMentor mentor = criarMentorPendente(email);

        String tokenRaw = "token-executar-aprovacao-123";
        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                mentor, calcularSha256(tokenRaw), "APROVAR", LocalDateTime.now(), LocalDateTime.now().plusDays(7)
        );
        tokenRepository.save(token);

        // 1. Validar que GET no endpoint de execução é rejeitado (405 Method Not Allowed)
        mockMvc.perform(get("/api/mentoria/decisao-admin/executar"))
                .andExpect(status().isMethodNotAllowed());

        // 2. Executar via POST seguro
        ExecutarDecisaoMentorDTO dto = new ExecutarDecisaoMentorDTO(tokenRaw, null);
        mockMvc.perform(post("/api/mentoria/decisao-admin/executar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sucesso").value(true))
                .andExpect(jsonPath("$.status").value("APROVADO"));

        // 3. Validar atualização no banco de dados
        PerfilMentor mentorAtualizado = perfilMentorRepository.findById(mentor.getId()).orElseThrow();
        assertEquals(StatusMentor.APROVADO, mentorAtualizado.getStatus());

        // 4. Validar que o token foi marcado como usado
        TokenAprovacaoMentor tokenAtualizado = tokenRepository.findByTokenHash(calcularSha256(tokenRaw)).orElseThrow();
        assertNotNull(tokenAtualizado.getUsadoEm());

        // 5. Segunda tentativa com o mesmo token é rejeitada com 400 (reutilização)
        mockMvc.perform(post("/api/mentoria/decisao-admin/executar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PATCH /api/mentoria/admin/mentores/{id}/status requer admin; usuário comum recebe 403 Forbidden")
    void adminLegadoEndpoint_ProtegidoContraUsuarioComum() throws Exception {
        String emailMentor = "mentor-alvo-" + System.nanoTime() + "@teste.com";
        PerfilMentor mentor = criarMentorPendente(emailMentor);

        // Cria usuário comum
        String emailComum = "comum-" + System.nanoTime() + "@teste.com";
        emailsParaLimpeza.add(emailComum);
        Usuario usuarioComum = new Usuario();
        usuarioComum.setNome("Usuário Comum");
        usuarioComum.setEmail(emailComum);
        usuarioComum.setSenhaHash(passwordEncoder.encode("Senha123!"));
        usuarioComum.setDataNascimento(LocalDate.of(2000, 1, 1));
        usuarioComum.setStatus(StatusUsuario.ATIVO);
        usuarioComum.setEmailVerificado(true);
        usuarioComum.setCriadoEm(LocalDateTime.now());
        usuarioComum.setAtualizadoEm(LocalDateTime.now());
        Usuario salvoComum = usuarioRepository.save(usuarioComum);
        String jwtComum = jwtService.gerarToken(salvoComum);

        AtualizarStatusMentorDTO dto = new AtualizarStatusMentorDTO();
        dto.setStatus(StatusMentor.APROVADO);

        // 1. Chamada sem autenticação -> 401 Unauthorized
        mockMvc.perform(patch("/api/mentoria/admin/mentores/" + mentor.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnauthorized());

        // 2. Chamada com usuário comum autenticado -> 403 Forbidden
        mockMvc.perform(patch("/api/mentoria/admin/mentores/" + mentor.getId() + "/status")
                        .header("Authorization", "Bearer " + jwtComum)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());

        // 3. Chamada com usuário administrador oficial (farolautenticacao@gmail.com) -> 200 OK
        String emailAdmin = "farolautenticacao@gmail.com";
        emailsParaLimpeza.add(emailAdmin);
        Usuario usuarioAdmin = new Usuario();
        usuarioAdmin.setNome("Administrador Farol");
        usuarioAdmin.setEmail(emailAdmin);
        usuarioAdmin.setSenhaHash(passwordEncoder.encode("SenhaAdmin123!"));
        usuarioAdmin.setDataNascimento(LocalDate.of(1990, 1, 1));
        usuarioAdmin.setStatus(StatusUsuario.ATIVO);
        usuarioAdmin.setEmailVerificado(true);
        usuarioAdmin.setCriadoEm(LocalDateTime.now());
        usuarioAdmin.setAtualizadoEm(LocalDateTime.now());
        Usuario salvoAdmin = usuarioRepository.save(usuarioAdmin);
        String jwtAdmin = jwtService.gerarToken(salvoAdmin);

        mockMvc.perform(patch("/api/mentoria/admin/mentores/" + mentor.getId() + "/status")
                        .header("Authorization", "Bearer " + jwtAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"));
    }

    @Test
    @DisplayName("POST /api/mentoria/solicitar-analise autenticado gera tokens e dispara e-mail administrativo")
    void solicitarAnalise_Autenticado_GeraTokensENotificaAdmin() throws Exception {
        String emailMentor = "mentor-solicitar-" + System.nanoTime() + "@teste.com";
        PerfilMentor mentor = criarMentorPendente(emailMentor);
        String jwt = jwtService.gerarToken(mentor.getUsuario());

        mockMvc.perform(post("/api/mentoria/solicitar-analise")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem").value("Solicitação de análise enviada com sucesso para a equipe do Farol."));

        mockMvc.perform(post("/api/mentoria/solicitar-analise")
                        .header("Authorization", "Bearer " + jwt))
                .andExpect(status().isConflict());

        // Valida que tokens foram gerados no banco
        var tokens = tokenRepository.findByMentorIdAndUsadoEmIsNull(mentor.getId());
        assertEquals(2, tokens.size(), "Deveria ter gerado 2 tokens ativos (aprovar e rejeitar)");
    }
}
