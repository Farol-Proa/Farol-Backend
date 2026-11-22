package com.farol.farol_backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.farol.farol_backend.dto.NotaRequestDTO;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.service.NotaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

class NotaServiceTest {
    private NotaRepository notas;
    private UsuarioRepository usuarios;
    private ObjetivoRepository objetivos;
    private EtapaRepository etapas;
    private NotaService service;
    private ObjectMapper json;

    @BeforeEach void setup() {
        notas = mock(NotaRepository.class);
        usuarios = mock(UsuarioRepository.class);
        objetivos = mock(ObjetivoRepository.class);
        etapas = mock(EtapaRepository.class);
        json = new ObjectMapper();
        service = new NotaService(notas, usuarios, objetivos, etapas);
    }

    @Test void rejeitaDuasAssociacoesAntesDePersistir() throws Exception {
        var content = json.readTree("[]");
        var dto = new NotaRequestDTO("Título", content, 1L, 2L);
        var erro = assertThrows(ResponseStatusException.class, () -> service.criar(dto, "user@test.invalid"));
        assertEquals(400, erro.getStatusCode().value());
        verifyNoInteractions(notas, usuarios, objetivos, etapas);
    }

    @Test void aceitaDocumentoVazioMasEscondeMapaDeOutroUsuarioCom404() throws Exception {
        when(objetivos.findByIdAndUsuarioEmail(9L, "user@test.invalid")).thenReturn(java.util.Optional.empty());
        var dto = new NotaRequestDTO("Título", json.readTree("[]"), 9L, null);
        var erro = assertThrows(ResponseStatusException.class, () -> service.criar(dto, "user@test.invalid"));
        assertEquals(404, erro.getStatusCode().value());
        verify(objetivos).findByIdAndUsuarioEmail(9L, "user@test.invalid");
        verifyNoInteractions(notas);
    }

    @Test void atualizacaoDeNotaInexistenteRetorna404() throws Exception {
        when(notas.findByIdAndUsuarioEmail(4L, "user@test.invalid")).thenReturn(java.util.Optional.empty());
        var dto = new com.farol.farol_backend.dto.NotaAtualizacaoDTO("Título", json.readTree("[]"), null, null, 0L);
        var erro = assertThrows(ResponseStatusException.class, () -> service.atualizar(4L, dto, "user@test.invalid"));
        assertEquals(404, erro.getStatusCode().value());
    }
}
