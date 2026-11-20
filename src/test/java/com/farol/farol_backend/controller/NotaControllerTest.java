package com.farol.farol_backend.controller;

import com.farol.farol_backend.dto.NotaRespostaDTO;
import com.farol.farol_backend.model.Nota;
import com.farol.farol_backend.service.NotaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NotaControllerTest {
    private NotaService notaService;
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        notaService = mock(NotaService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new NotaController(notaService)).build();
    }

    @Test
    void expoeConsultaCriacaoEdicaoEExclusaoComIdentidadeAutenticada() throws Exception {
        var autenticacao = new UsernamePasswordAuthenticationToken("ana@farol.test", "token");
        Nota nota = new Nota();
        nota.setId(4L);
        nota.setTexto("Revisar plano");
        nota.setConcluida(false);
        when(notaService.listar("ana@farol.test")).thenReturn(List.of(new NotaRespostaDTO(nota)));
        when(notaService.criar(any(), eq("ana@farol.test"))).thenReturn(new NotaRespostaDTO(nota));
        when(notaService.atualizar(eq(4L), any(), eq("ana@farol.test"))).thenReturn(new NotaRespostaDTO(nota));

        mockMvc.perform(get("/api/notas").principal(autenticacao))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].texto").value("Revisar plano"));
        mockMvc.perform(post("/api/notas").principal(autenticacao).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"Revisar plano\",\"concluida\":false}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(4));
        mockMvc.perform(put("/api/notas/4").principal(autenticacao).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"Revisar plano\",\"concluida\":true}"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/notas/4").principal(autenticacao))
                .andExpect(status().isNoContent());

        verify(notaService).listar("ana@farol.test");
        verify(notaService).criar(any(), eq("ana@farol.test"));
        verify(notaService).atualizar(eq(4L), any(), eq("ana@farol.test"));
        verify(notaService).excluir(4L, "ana@farol.test");
    }
}