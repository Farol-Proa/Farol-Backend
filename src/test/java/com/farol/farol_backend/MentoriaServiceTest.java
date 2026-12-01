package com.farol.farol_backend;

import com.farol.farol_backend.dto.CadastroMentorDTO;
import com.farol.farol_backend.model.PerfilMentor;
import com.farol.farol_backend.model.StatusMentor;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.service.MentoriaService;
import com.farol.farol_backend.service.email.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MentoriaServiceTest {
    private static final String EMAIL = "candidato@farol.local";
    private final PerfilMentorRepository perfis = mock(PerfilMentorRepository.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final TokenAprovacaoMentorRepository tokens = mock(TokenAprovacaoMentorRepository.class);
    private final EmailService emails = mock(EmailService.class);
    private final MentoriaService service = new MentoriaService(perfis, mock(SolicitacaoMentoriaRepository.class),
            mock(VinculoMentoriaRepository.class), usuarios, tokens, emails, "admin@farol.local", "http://localhost:5173", 7);
    private final Usuario candidato = new Usuario();

    @BeforeEach
    void configurarConta() {
        candidato.setEmail(EMAIL);
        candidato.setNome("Conta existente");
        candidato.setEmailVerificado(true);
        ReflectionTestUtils.setField(candidato, "id", 11L);
        when(usuarios.findByEmailForUpdate(EMAIL)).thenReturn(Optional.of(candidato));
    }

    private CadastroMentorDTO dadosProfissionais() {
        CadastroMentorDTO dto = new CadastroMentorDTO();
        dto.setLinkedin("https://linkedin.com/in/candidato");
        dto.setCargo("Engenheiro");
        dto.setArea("Tecnologia");
        dto.setBio("Experiência em desenvolvimento web.");
        dto.setDisponibilidade(List.of("Noite"));
        dto.setLinkReuniaoPadrao("https://meet.google.com/abc-defg-hij");
        return dto;
    }

    @Test
    void associaContaExistenteEEnviaUmaAnalise() {
        when(perfis.save(any(PerfilMentor.class))).thenAnswer(inv -> {
            PerfilMentor perfil = inv.getArgument(0);
            ReflectionTestUtils.setField(perfil, "id", 20L);
            return perfil;
        });

        var resposta = service.cadastrarMentor(dadosProfissionais(), EMAIL);

        assertEquals(StatusMentor.PENDENTE, resposta.getStatus());
        assertEquals(11L, resposta.getUsuarioId());
        assertEquals("Conta existente", resposta.getNome());
        assertTrue(resposta.getAnaliseEnviada());
        verify(usuarios, never()).save(any());
        verify(emails).enviarNotificacaoNovoMentorAdmin(eq("admin@farol.local"), any(), anyString(), anyString());
    }

    @Test
    void impedeNovaCandidaturaQuandoJaHaPerfil() {
        when(perfis.existsByUsuario(candidato)).thenReturn(true);

        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.cadastrarMentor(dadosProfissionais(), EMAIL)).getStatusCode());
        verify(perfis, never()).save(any());
        verifyNoInteractions(emails, tokens);
    }

    @Test
    void impedeCadastroSemContaVerificada() {
        candidato.setEmailVerificado(false);

        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.cadastrarMentor(dadosProfissionais(), null)).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.cadastrarMentor(dadosProfissionais(), EMAIL)).getStatusCode());
        verifyNoInteractions(perfis, emails);
    }

    @Test
    void recusaPerfilComEnderecoForaDoLinkedin() {
        CadastroMentorDTO dto = dadosProfissionais();
        dto.setLinkedin("https://falso-linkedin.com/in/candidato");

        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.cadastrarMentor(dto, EMAIL)).getStatusCode());
        verify(perfis, never()).save(any());
        verifyNoInteractions(emails);
    }

    @Test
    void diretorioOmiteEmailESalaPrivada() {
        PerfilMentor perfil = new PerfilMentor();
        perfil.setUsuario(candidato);
        perfil.setLinkReuniaoPadrao("https://meet.google.com/privado");
        perfil.setStatus(StatusMentor.APROVADO);
        when(perfis.findByStatus(StatusMentor.APROVADO)).thenReturn(List.of(perfil));

        var listado = service.listarMentoresAprovados().getFirst();

        assertEquals("Conta existente", listado.getNome());
        assertNull(listado.getEmail());
        assertNull(listado.getLinkReuniaoPadrao());
    }
}
