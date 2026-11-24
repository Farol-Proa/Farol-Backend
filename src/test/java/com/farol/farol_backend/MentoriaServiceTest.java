package com.farol.farol_backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.farol.farol_backend.dto.CadastroMentorDTO;
import com.farol.farol_backend.dto.PerfilMentorRespostaDTO;
import com.farol.farol_backend.model.PerfilMentor;
import com.farol.farol_backend.model.StatusMentor;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.PerfilMentorRepository;
import com.farol.farol_backend.repository.SolicitacaoMentoriaRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.repository.VinculoMentoriaRepository;
import com.farol.farol_backend.service.ContaTokenService;
import com.farol.farol_backend.service.MentoriaService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class MentoriaServiceTest {

    private PerfilMentorRepository perfilMentorRepository;
    private SolicitacaoMentoriaRepository solicitacaoMentoriaRepository;
    private VinculoMentoriaRepository vinculoMentoriaRepository;
    private UsuarioRepository usuarioRepository;
    private PasswordEncoder passwordEncoder;
    private ContaTokenService contaTokenService;
    private MentoriaService mentoriaService;

    @BeforeEach
    void setUp() {
        perfilMentorRepository = mock(PerfilMentorRepository.class);
        solicitacaoMentoriaRepository = mock(SolicitacaoMentoriaRepository.class);
        vinculoMentoriaRepository = mock(VinculoMentoriaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        contaTokenService = mock(ContaTokenService.class);

        mentoriaService = new MentoriaService(
                perfilMentorRepository,
                solicitacaoMentoriaRepository,
                vinculoMentoriaRepository,
                usuarioRepository,
                passwordEncoder,
                contaTokenService
        );
    }

    @Test
    void cadastrarMentorNovoUsuarioEnviaCodigoVerificacaoEPerfilFicaPendente() {
        CadastroMentorDTO dto = new CadastroMentorDTO();
        dto.setNome("Mentor Teste");
        dto.setEmail("mentor@teste.com");
        dto.setSenha("SenhaForte123!");
        dto.setDataNascimento(LocalDate.of(1990, 1, 1));
        dto.setLinkedin("https://linkedin.com/in/mentor");
        dto.setCargo("Engenheiro de Software");
        dto.setArea("Tecnologia");
        dto.setHabilidades(List.of("Java", "Spring Boot"));
        dto.setBio("Bio do mentor");
        dto.setDisponibilidade(List.of("Segunda 19h"));
        dto.setLinkReuniaoPadrao("https://meet.google.com/abc-defg-hij");

        when(usuarioRepository.existsByEmailIgnoreCase("mentor@teste.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed_password");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 10L);
            return u;
        });
        when(perfilMentorRepository.existsByUsuario(any())).thenReturn(false);
        when(perfilMentorRepository.save(any(PerfilMentor.class))).thenAnswer(inv -> {
            PerfilMentor p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 20L);
            return p;
        });

        PerfilMentorRespostaDTO resposta = mentoriaService.cadastrarMentor(dto, null);

        assertNotNull(resposta);
        assertEquals(StatusMentor.PENDENTE, resposta.getStatus());

        // Confirma que enviou código de verificação
        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(contaTokenService).enviarCodigoVerificacao(usuarioCaptor.capture());
        Usuario usuarioCriado = usuarioCaptor.getValue();
        assertEquals("mentor@teste.com", usuarioCriado.getEmail());
        assertFalse(usuarioCriado.isEmailVerificado(), "O novo usuário mentor deve começar não verificado");
    }

    @Test
    void cadastrarMentorComEmailJaCadastradoLancaConflict() {
        CadastroMentorDTO dto = new CadastroMentorDTO();
        dto.setNome("Mentor Existente");
        dto.setEmail("ja_existe@teste.com");
        dto.setSenha("SenhaForte123!");

        when(usuarioRepository.existsByEmailIgnoreCase("ja_existe@teste.com")).thenReturn(true);

        org.springframework.web.server.ResponseStatusException ex = assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> mentoriaService.cadastrarMentor(dto, null)
        );
        assertEquals(org.springframework.http.HttpStatus.CONFLICT, ex.getStatusCode());
        verify(usuarioRepository, never()).save(any());
        verify(contaTokenService, never()).enviarCodigoVerificacao(any());
    }

    @Test
    void cadastrarMentorUsuarioAutenticadoNaoEnviaCodigoEPerfilFicaPendente() {
        CadastroMentorDTO dto = new CadastroMentorDTO();
        dto.setLinkedin("https://linkedin.com/in/mentor");
        dto.setCargo("Engenheiro");
        dto.setArea("Tecnologia");
        dto.setBio("Bio");
        dto.setLinkReuniaoPadrao("https://meet.google.com/abc");

        Usuario usuarioAutenticado = new Usuario();
        ReflectionTestUtils.setField(usuarioAutenticado, "id", 15L);
        usuarioAutenticado.setEmail("autenticado@teste.com");
        usuarioAutenticado.setEmailVerificado(true);

        when(usuarioRepository.findByEmail("autenticado@teste.com")).thenReturn(java.util.Optional.of(usuarioAutenticado));
        when(perfilMentorRepository.existsByUsuario(usuarioAutenticado)).thenReturn(false);
        when(perfilMentorRepository.save(any(PerfilMentor.class))).thenAnswer(inv -> {
            PerfilMentor p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 30L);
            return p;
        });

        PerfilMentorRespostaDTO resposta = mentoriaService.cadastrarMentor(dto, "autenticado@teste.com");

        assertNotNull(resposta);
        assertEquals(StatusMentor.PENDENTE, resposta.getStatus());
        verify(contaTokenService, never()).enviarCodigoVerificacao(any());
    }

    @Test
    void cadastrarMentorFalhaAoEnviarEmailNaoImpedeCadastroDoMentor() {
        CadastroMentorDTO dto = new CadastroMentorDTO();
        dto.setNome("Mentor SMTP Off");
        dto.setEmail("mentor_smtpoff@teste.com");
        dto.setSenha("SenhaForte123!");
        dto.setDataNascimento(LocalDate.of(1990, 1, 1));
        dto.setLinkedin("https://linkedin.com/in/mentor");
        dto.setCargo("Engenheiro de Software");
        dto.setArea("Tecnologia");
        dto.setBio("Bio");
        dto.setLinkReuniaoPadrao("https://meet.google.com/abc");

        when(usuarioRepository.existsByEmailIgnoreCase("mentor_smtpoff@teste.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed_password");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 12L);
            return u;
        });
        when(perfilMentorRepository.existsByUsuario(any())).thenReturn(false);
        when(perfilMentorRepository.save(any(PerfilMentor.class))).thenAnswer(inv -> {
            PerfilMentor p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 22L);
            return p;
        });
        doThrow(new org.springframework.mail.MailSendException("SMTP indisponível"))
                .when(contaTokenService).enviarCodigoVerificacao(any());

        PerfilMentorRespostaDTO resposta = mentoriaService.cadastrarMentor(dto, null);

        assertNotNull(resposta);
        assertEquals(StatusMentor.PENDENTE, resposta.getStatus());
        verify(perfilMentorRepository).save(any(PerfilMentor.class));
    }
}
