package com.farol.farol_backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.farol.farol_backend.dto.AtualizarStatusMentorDTO;
import com.farol.farol_backend.dto.DetalhesDecisaoMentorDTO;
import com.farol.farol_backend.dto.ExecutarDecisaoMentorDTO;
import com.farol.farol_backend.dto.ResultadoDecisaoMentorDTO;
import com.farol.farol_backend.event.UsuarioEmailVerificadoEvent;
import com.farol.farol_backend.model.PerfilMentor;
import com.farol.farol_backend.model.StatusMentor;
import com.farol.farol_backend.model.TokenAprovacaoMentor;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.service.MentoriaService;
import com.farol.farol_backend.service.email.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

class MentoriaDecisaoEmailTest {

    private PerfilMentorRepository perfilMentorRepository;
    private SolicitacaoMentoriaRepository solicitacaoMentoriaRepository;
    private VinculoMentoriaRepository vinculoMentoriaRepository;
    private UsuarioRepository usuarioRepository;
    private TokenAprovacaoMentorRepository tokenAprovacaoMentorRepository;
    private EmailService emailService;
    private MentoriaService mentoriaService;

    private final String adminEmail = "farolautenticacao@gmail.com";
    private final String frontendUrl = "http://localhost:5173";

    @BeforeEach
    void setUp() {
        perfilMentorRepository = mock(PerfilMentorRepository.class);
        solicitacaoMentoriaRepository = mock(SolicitacaoMentoriaRepository.class);
        vinculoMentoriaRepository = mock(VinculoMentoriaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        tokenAprovacaoMentorRepository = mock(TokenAprovacaoMentorRepository.class);
        emailService = mock(EmailService.class);

        mentoriaService = new MentoriaService(
                perfilMentorRepository,
                solicitacaoMentoriaRepository,
                vinculoMentoriaRepository,
                usuarioRepository,
                tokenAprovacaoMentorRepository,
                emailService,
                adminEmail,
                frontendUrl,
                7
        );
    }

    private String calcularHash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private PerfilMentor criarPerfilMentorExemplo(Long id, StatusMentor status) {
        Usuario u = new Usuario();
        ReflectionTestUtils.setField(u, "id", 100L);
        u.setNome("Maria Silva");
        u.setEmail("maria@exemplo.com");

        PerfilMentor p = new PerfilMentor();
        ReflectionTestUtils.setField(p, "id", id);
        p.setUsuario(u);
        p.setCargo("Senior Developer");
        p.setArea("Tecnologia da Informação");
        p.setLinkedin("https://linkedin.com/in/mariasilva");
        p.setHabilidades("Java, Spring, Docker");
        p.setBio("10 anos de experiência em backend.");
        p.setDisponibilidade("Segundas e quartas 19h");
        p.setLinkReuniaoPadrao("https://meet.google.com/xyz-test");
        p.setStatus(status);
        return p;
    }

    @Test
    @DisplayName("Cadastro de mentor PENDENTE dispara e-mail administrativo com tokens seguros e links para o frontend")
    void notificarAdminNovoMentor_GeraTokensSeguroEEnviaEmailAdmin() {
        PerfilMentor perfil = criarPerfilMentorExemplo(10L, StatusMentor.PENDENTE);

        mentoriaService.notificarAdminNovoMentor(perfil);

        // Verifica invalidação de tokens anteriores
        verify(tokenAprovacaoMentorRepository).invalidarAtivosDoMentor(eq(10L), any(LocalDateTime.class));

        // Captura tokens salvos
        ArgumentCaptor<TokenAprovacaoMentor> tokenCaptor = ArgumentCaptor.forClass(TokenAprovacaoMentor.class);
        verify(tokenAprovacaoMentorRepository, times(2)).save(tokenCaptor.capture());

        List<TokenAprovacaoMentor> tokensSalvos = tokenCaptor.getAllValues();
        assertEquals(2, tokensSalvos.size());

        boolean temAprovar = tokensSalvos.stream().anyMatch(t -> "APROVAR".equals(t.getAcao()));
        boolean temRejeitar = tokensSalvos.stream().anyMatch(t -> "REJEITAR".equals(t.getAcao()));
        assertTrue(temAprovar, "Deveria ter token de aprovação");
        assertTrue(temRejeitar, "Deveria ter token de rejeição");

        for (TokenAprovacaoMentor t : tokensSalvos) {
            assertEquals(64, t.getTokenHash().length(), "O hash deve ter 64 caracteres hexadecimais (SHA-256)");
            assertTrue(t.getExpiraEm().isAfter(LocalDateTime.now()), "O token deve ter validade futura");
            assertNull(t.getUsadoEm(), "O token deve iniciar não utilizado");
        }

        // Verifica envio de e-mail ao admin
        ArgumentCaptor<String> adminEmailCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<PerfilMentor> perfilCaptor = ArgumentCaptor.forClass(PerfilMentor.class);
        ArgumentCaptor<String> linkAprovarCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> linkRejeitarCaptor = ArgumentCaptor.forClass(String.class);

        verify(emailService).enviarNotificacaoNovoMentorAdmin(
                adminEmailCaptor.capture(),
                perfilCaptor.capture(),
                linkAprovarCaptor.capture(),
                linkRejeitarCaptor.capture()
        );

        assertEquals(adminEmail, adminEmailCaptor.getValue());
        assertEquals(perfil, perfilCaptor.getValue());
        assertTrue(linkAprovarCaptor.getValue().startsWith(frontendUrl + "/confirmar-mentor?token="));
        assertTrue(linkAprovarCaptor.getValue().contains("&acao=aprovar"));
        assertTrue(linkRejeitarCaptor.getValue().startsWith(frontendUrl + "/confirmar-mentor?token="));
        assertTrue(linkRejeitarCaptor.getValue().contains("&acao=rejeitar"));
    }

    @Test
    @DisplayName("Obter detalhes com token válido retorna dados do candidato e ação correspondente")
    void obterDetalhesDecisaoPorToken_TokenValidoRetornaDados() {
        String tokenRaw = "token-seguro-teste-12345678901234";
        String hash = calcularHash(tokenRaw);
        PerfilMentor perfil = criarPerfilMentorExemplo(12L, StatusMentor.PENDENTE);

        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                perfil, hash, "APROVAR", LocalDateTime.now(), LocalDateTime.now().plusDays(7)
        );

        when(tokenAprovacaoMentorRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));

        DetalhesDecisaoMentorDTO detalhes = mentoriaService.obterDetalhesDecisaoPorToken(tokenRaw);

        assertNotNull(detalhes);
        assertTrue(detalhes.isValido());
        assertEquals(12L, detalhes.getMentorId());
        assertEquals("Maria Silva", detalhes.getNome());
        assertEquals("maria@exemplo.com", detalhes.getEmail());
        assertEquals("Senior Developer", detalhes.getCargo());
        assertEquals("Tecnologia da Informação", detalhes.getArea());
        assertEquals("APROVAR", detalhes.getAcao());
        assertEquals("PENDENTE", detalhes.getStatusAtual());
    }

    @Test
    @DisplayName("Obter detalhes com token expirado lança Bad Request")
    void obterDetalhesDecisaoPorToken_TokenExpiradoLancaBadRequest() {
        String tokenRaw = "token-expirado";
        String hash = calcularHash(tokenRaw);
        PerfilMentor perfil = criarPerfilMentorExemplo(12L, StatusMentor.PENDENTE);

        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                perfil, hash, "APROVAR", LocalDateTime.now().minusDays(10), LocalDateTime.now().minusDays(1)
        );

        when(tokenAprovacaoMentorRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.obterDetalhesDecisaoPorToken(tokenRaw));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("expirou"));
    }

    @Test
    @DisplayName("Obter detalhes com token já utilizado lança Bad Request")
    void obterDetalhesDecisaoPorToken_TokenJaUtilizadoLancaBadRequest() {
        String tokenRaw = "token-usado";
        String hash = calcularHash(tokenRaw);
        PerfilMentor perfil = criarPerfilMentorExemplo(12L, StatusMentor.PENDENTE);

        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                perfil, hash, "APROVAR", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(5)
        );
        token.setUsadoEm(LocalDateTime.now().minusMinutes(10));

        when(tokenAprovacaoMentorRepository.findByTokenHash(hash)).thenReturn(Optional.of(token));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.obterDetalhesDecisaoPorToken(tokenRaw));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("já foi utilizado"));
    }

    @Test
    @DisplayName("Executar aprovação com token válido aprova mentor, invalida tokens e envia e-mail comemorativo")
    void executarDecisaoPorToken_Aprovar_AtualizaStatusEEnviaEmail() {
        String tokenRaw = "token-aprovacao-ok";
        String hash = calcularHash(tokenRaw);
        PerfilMentor perfil = criarPerfilMentorExemplo(15L, StatusMentor.PENDENTE);

        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                perfil, hash, "APROVAR", LocalDateTime.now(), LocalDateTime.now().plusDays(7)
        );

        when(tokenAprovacaoMentorRepository.findByTokenHashForUpdate(hash)).thenReturn(Optional.of(token));
        when(perfilMentorRepository.save(any(PerfilMentor.class))).thenAnswer(inv -> inv.getArgument(0));

        ExecutarDecisaoMentorDTO dto = new ExecutarDecisaoMentorDTO(tokenRaw, null);
        ResultadoDecisaoMentorDTO resultado = mentoriaService.executarDecisaoPorToken(dto);

        assertNotNull(resultado);
        assertTrue(resultado.isSucesso());
        assertEquals(StatusMentor.APROVADO, resultado.getStatus());
        assertEquals(StatusMentor.APROVADO, perfil.getStatus());
        assertNotNull(token.getUsadoEm(), "O token deve ser marcado como usado");

        // Invalida outros tokens pendentes
        verify(tokenAprovacaoMentorRepository).invalidarAtivosDoMentor(eq(15L), any(LocalDateTime.class));

        // Envia e-mail de aprovação
        verify(emailService).enviarNotificacaoMentorAprovado("maria@exemplo.com", "Maria Silva");
        verify(emailService, never()).enviarNotificacaoMentorRejeitado(anyString(), anyString(), any());
    }

    @Test
    @DisplayName("Executar rejeição com token válido e motivo rejeita mentor e envia e-mail com justificativa")
    void executarDecisaoPorToken_Rejeitar_AtualizaStatusComMotivoEEnviaEmail() {
        String tokenRaw = "token-rejeicao-ok";
        String hash = calcularHash(tokenRaw);
        PerfilMentor perfil = criarPerfilMentorExemplo(16L, StatusMentor.PENDENTE);

        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                perfil, hash, "REJEITAR", LocalDateTime.now(), LocalDateTime.now().plusDays(7)
        );

        when(tokenAprovacaoMentorRepository.findByTokenHashForUpdate(hash)).thenReturn(Optional.of(token));
        when(perfilMentorRepository.save(any(PerfilMentor.class))).thenAnswer(inv -> inv.getArgument(0));

        ExecutarDecisaoMentorDTO dto = new ExecutarDecisaoMentorDTO(tokenRaw, "Experiência não condiz com a trilha.");
        ResultadoDecisaoMentorDTO resultado = mentoriaService.executarDecisaoPorToken(dto);

        assertNotNull(resultado);
        assertTrue(resultado.isSucesso());
        assertEquals(StatusMentor.REJEITADO, resultado.getStatus());
        assertEquals(StatusMentor.REJEITADO, perfil.getStatus());
        assertEquals("Experiência não condiz com a trilha.", perfil.getMotivoRejeicao());

        verify(emailService).enviarNotificacaoMentorRejeitado("maria@exemplo.com", "Maria Silva", "Experiência não condiz com a trilha.");
        verify(emailService, never()).enviarNotificacaoMentorAprovado(anyString(), anyString());
    }

    @Test
    @DisplayName("Tentativa de reutilização de token já utilizado é impedida")
    void executarDecisaoPorToken_ReutilizacaoImpedida() {
        String tokenRaw = "token-ja-usado";
        String hash = calcularHash(tokenRaw);
        PerfilMentor perfil = criarPerfilMentorExemplo(17L, StatusMentor.PENDENTE);

        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                perfil, hash, "APROVAR", LocalDateTime.now().minusHours(1), LocalDateTime.now().plusDays(6)
        );
        token.setUsadoEm(LocalDateTime.now().minusMinutes(5));

        when(tokenAprovacaoMentorRepository.findByTokenHashForUpdate(hash)).thenReturn(Optional.of(token));

        ExecutarDecisaoMentorDTO dto = new ExecutarDecisaoMentorDTO(tokenRaw, null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.executarDecisaoPorToken(dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(perfilMentorRepository, never()).save(any());
        verify(emailService, never()).enviarNotificacaoMentorAprovado(anyString(), anyString());
    }

    @Test
    @DisplayName("Tentativa de aprovação duplicada (mentor já aprovado) é impedida")
    void executarDecisaoPorToken_MentorJaAprovadoImpedida() {
        String tokenRaw = "token-mentor-ja-aprovado";
        String hash = calcularHash(tokenRaw);
        PerfilMentor perfil = criarPerfilMentorExemplo(18L, StatusMentor.APROVADO);

        TokenAprovacaoMentor token = new TokenAprovacaoMentor(
                perfil, hash, "APROVAR", LocalDateTime.now(), LocalDateTime.now().plusDays(7)
        );

        when(tokenAprovacaoMentorRepository.findByTokenHashForUpdate(hash)).thenReturn(Optional.of(token));

        ExecutarDecisaoMentorDTO dto = new ExecutarDecisaoMentorDTO(tokenRaw, null);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.executarDecisaoPorToken(dto));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("já foi avaliado"));
    }

    @Test
    @DisplayName("Endpoint administrativo legado: usuário comum recebe 403 Forbidden")
    void atualizarStatusMentor_UsuarioComumRecebeForbidden() {
        AtualizarStatusMentorDTO dto = new AtualizarStatusMentorDTO();
        dto.setStatus(StatusMentor.APROVADO);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.atualizarStatusMentor(19L, dto, "usuario.comum@gmail.com"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Acesso negado"));
        verify(perfilMentorRepository, never()).save(any());
    }

    @Test
    @DisplayName("Endpoint administrativo legado: solicitante nulo recebe 403 Forbidden")
    void atualizarStatusMentor_SolicitanteNuloRecebeForbidden() {
        AtualizarStatusMentorDTO dto = new AtualizarStatusMentorDTO();
        dto.setStatus(StatusMentor.APROVADO);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> mentoriaService.atualizarStatusMentor(19L, dto, null));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(perfilMentorRepository, never()).save(any());
    }

    @Test
    @DisplayName("Endpoint administrativo legado: administrador autorizado tem sucesso e notifica candidato")
    void atualizarStatusMentor_AdministradorTemSucesso() {
        PerfilMentor perfil = criarPerfilMentorExemplo(20L, StatusMentor.PENDENTE);
        when(perfilMentorRepository.findById(20L)).thenReturn(Optional.of(perfil));
        when(perfilMentorRepository.save(any(PerfilMentor.class))).thenAnswer(inv -> inv.getArgument(0));

        AtualizarStatusMentorDTO dto = new AtualizarStatusMentorDTO();
        dto.setStatus(StatusMentor.APROVADO);

        var resposta = mentoriaService.atualizarStatusMentor(20L, dto, adminEmail);

        assertNotNull(resposta);
        assertEquals(StatusMentor.APROVADO, perfil.getStatus());
        verify(emailService).enviarNotificacaoMentorAprovado("maria@exemplo.com", "Maria Silva");
    }

    @Test
    @DisplayName("Evento de confirmação de e-mail do usuário dispara notificação administrativa se o mentor estiver PENDENTE")
    void aoVerificarEmailUsuario_DisparaNotificacaoAoAdmin() {
        PerfilMentor perfil = criarPerfilMentorExemplo(21L, StatusMentor.PENDENTE);
        when(usuarioRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(perfil.getUsuario()));
        when(perfilMentorRepository.findByUsuarioId(100L)).thenReturn(Optional.of(perfil));

        UsuarioEmailVerificadoEvent event = new UsuarioEmailVerificadoEvent(100L);
        mentoriaService.aoVerificarEmailUsuario(event);

        verify(emailService).enviarNotificacaoNovoMentorAdmin(eq(adminEmail), eq(perfil), anyString(), anyString());
    }

    @Test
    @DisplayName("Evento de confirmação de e-mail não dispara notificação se mentor não estiver PENDENTE")
    void aoVerificarEmailUsuario_NaoDisparaSeJaAprovado() {
        PerfilMentor perfil = criarPerfilMentorExemplo(22L, StatusMentor.APROVADO);
        when(usuarioRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(perfil.getUsuario()));
        when(perfilMentorRepository.findByUsuarioId(100L)).thenReturn(Optional.of(perfil));

        UsuarioEmailVerificadoEvent event = new UsuarioEmailVerificadoEvent(100L);
        mentoriaService.aoVerificarEmailUsuario(event);

        verify(emailService, never()).enviarNotificacaoNovoMentorAdmin(anyString(), any(), anyString(), anyString());
    }

    @Test
    @DisplayName("Consultar perfil legado sem tokens informa que falta envio, sem mandar e-mail")
    void obterPerfilAtual_MentorPendenteSemTokens_NaoNotificaAdmin() {
        PerfilMentor perfil = criarPerfilMentorExemplo(23L, StatusMentor.PENDENTE);
        perfil.getUsuario().setEmailVerificado(true);

        when(perfilMentorRepository.findByUsuarioEmail("maria@exemplo.com")).thenReturn(Optional.of(perfil));

        var resposta = mentoriaService.obterPerfilAtual("maria@exemplo.com");

        assertFalse(resposta.getAnaliseEnviada());
        verifyNoInteractions(emailService);
    }

    @Test
    @DisplayName("solicitarAnaliseManual dispara notificação de análise para a equipe administrativa")
    void solicitarAnaliseManual_MentorPendente_DisparaNotificacaoAoAdmin() {
        PerfilMentor perfil = criarPerfilMentorExemplo(24L, StatusMentor.PENDENTE);
        perfil.getUsuario().setEmailVerificado(true);

        when(usuarioRepository.findByEmailForUpdate("maria@exemplo.com")).thenReturn(Optional.of(perfil.getUsuario()));
        when(perfilMentorRepository.findByUsuario(perfil.getUsuario())).thenReturn(Optional.of(perfil));
        when(tokenAprovacaoMentorRepository.existsByMentorId(24L)).thenReturn(false, true);

        mentoriaService.solicitarAnaliseMentor("maria@exemplo.com");

        assertEquals(org.springframework.http.HttpStatus.CONFLICT, assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> mentoriaService.solicitarAnaliseMentor("maria@exemplo.com")).getStatusCode());
        verify(emailService).enviarNotificacaoNovoMentorAdmin(eq(adminEmail), eq(perfil), anyString(), anyString());
    }
}
