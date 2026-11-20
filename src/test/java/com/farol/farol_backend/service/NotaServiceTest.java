package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.NotaCadastroDTO;
import com.farol.farol_backend.dto.NotaRespostaDTO;
import com.farol.farol_backend.model.Nota;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.NotaRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotaServiceTest {
    private NotaRepository notaRepository;
    private UsuarioRepository usuarioRepository;
    private NotaService notaService;

    @BeforeEach
    void configurar() {
        notaRepository = mock(NotaRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        notaService = new NotaService(notaRepository, usuarioRepository);
    }

    @Test
    void criaNotaVinculadaAoUsuarioAutenticado() {
        Usuario usuario = new Usuario();
        usuario.setEmail("ana@farol.test");
        when(usuarioRepository.findByEmail("ana@farol.test")).thenReturn(Optional.of(usuario));
        when(notaRepository.save(any(Nota.class))).thenAnswer(invocacao -> {
            Nota nota = invocacao.getArgument(0);
            nota.setId(3L);
            return nota;
        });
        NotaCadastroDTO dto = new NotaCadastroDTO();
        dto.setTexto("Revisar plano");
        dto.setConcluida(false);

        NotaRespostaDTO criada = notaService.criar(dto, "ana@farol.test");

        assertEquals(3L, criada.getId());
        assertEquals("Revisar plano", criada.getTexto());
        assertFalse(criada.getConcluida());
        verify(notaRepository).save(argThat(nota -> nota.getUsuario() == usuario));
    }

    @Test
    void listaSomenteNotasDoUsuarioAutenticado() {
        when(notaRepository.findAllByUsuarioEmailOrderByIdAsc("ana@farol.test"))
                .thenReturn(List.of(nota(1L, "Nota de Ana", false)));

        List<NotaRespostaDTO> notas = notaService.listar("ana@farol.test");

        assertEquals(1, notas.size());
        assertEquals("Nota de Ana", notas.getFirst().getTexto());
        verify(notaRepository).findAllByUsuarioEmailOrderByIdAsc("ana@farol.test");
    }

    @Test
    void atualizaNotaDoUsuarioAutenticado() {
        when(notaRepository.findByIdAndUsuarioEmail(7L, "ana@farol.test"))
                .thenReturn(Optional.of(nota(7L, "Antes", false)));
        when(notaRepository.save(any(Nota.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
        NotaCadastroDTO dto = new NotaCadastroDTO();
        dto.setTexto("Depois");
        dto.setConcluida(true);

        NotaRespostaDTO atualizada = notaService.atualizar(7L, dto, "ana@farol.test");

        assertEquals("Depois", atualizada.getTexto());
        assertTrue(atualizada.getConcluida());
    }

    @Test
    void recusaAcessoANotaDeOutroUsuario() {
        when(notaRepository.findByIdAndUsuarioEmail(7L, "ana@farol.test"))
                .thenReturn(Optional.empty());
        NotaCadastroDTO dto = new NotaCadastroDTO();
        dto.setTexto("Alteração indevida");

        var erroAtualizacao = assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> notaService.atualizar(7L, dto, "ana@farol.test"));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, erroAtualizacao.getStatusCode());
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> notaService.excluir(7L, "ana@farol.test"));
        verify(notaRepository, never()).save(any(Nota.class));
        verify(notaRepository, never()).delete(any(Nota.class));
    }

    private Nota nota(Long id, String texto, boolean concluida) {
        Nota nota = new Nota();
        nota.setId(id);
        nota.setTexto(texto);
        nota.setConcluida(concluida);
        return nota;
    }

    @Test
    void excluiNotaDoUsuarioAutenticado() {
        Nota nota = nota(7L, "Nota", false);
        when(notaRepository.findByIdAndUsuarioEmail(7L, "ana@farol.test"))
                .thenReturn(Optional.of(nota));

        notaService.excluir(7L, "ana@farol.test");

        verify(notaRepository).delete(nota);
    }
}