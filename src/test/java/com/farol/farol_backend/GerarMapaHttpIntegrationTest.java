package com.farol.farol_backend;

import com.farol.farol_backend.controller.ObjetivoController;
import com.farol.farol_backend.dto.GerarMapaIaRequestDTO;
import com.farol.farol_backend.dto.MapaArvoreDTO;
import com.farol.farol_backend.service.MapaArvoreService;
import com.farol.farol_backend.service.ObjetivoService;
import com.farol.farol_backend.service.ai.GenerationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ObjetivoController.class)
class GerarMapaHttpIntegrationTest {

    @Autowired
    private MockMvc http;

    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private ObjetivoService objetivoService;

    @MockitoBean
    private MapaArvoreService mapaArvoreService;

    @MockitoBean
    private GenerationService generationService;

    @Test
    @WithMockUser(username = "aluno@farol.local")
    @DisplayName("POST /api/objetivos/gerar deve responder 201 Created e retornar o MapaArvoreDTO gerado")
    void deveGerarMapaComIaERetornar201() throws Exception {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO(
                "Aprender Spring Boot do Zero",
                "Iniciante",
                "Java básico",
                10,
                8,
                "Foco em APIs REST"
        );

        MapaArvoreDTO.Ilha ilha1 = new MapaArvoreDTO.Ilha(
                10L, "Fundamentos", "Desc", 0, 150.0, 120.0, null, false, 0, List.of(), List.of()
        );
        MapaArvoreDTO.Ilha ilha2 = new MapaArvoreDTO.Ilha(
                11L, "APIs REST", "Desc", 1, 480.0, 120.0, null, false, 0, List.of(), List.of()
        );
        MapaArvoreDTO.Conexao conexao = new MapaArvoreDTO.Conexao(1L, 10L, 11L);

        MapaArvoreDTO mapaEsperado = new MapaArvoreDTO(
                1L, "Trilha: Aprender Spring Boot do Zero", "Plano gerado por IA",
                "NAO_INICIADO", LocalDate.now().plusDays(60), "MEDIA",
                List.of(ilha1, ilha2), List.of(conexao), new MapaArvoreDTO.DestinoFinal(344, 0, ilha2.id())
        );

        when(generationService.gerarMapa(any(GerarMapaIaRequestDTO.class), eq("aluno@farol.local")))
                .thenReturn(mapaEsperado);

        http.perform(post("/api/objetivos/gerar")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.titulo", containsString("Spring Boot")))
                .andExpect(jsonPath("$.etapas", hasSize(2)))
                .andExpect(jsonPath("$.etapas[0].posicaoX", is(150.0)))
                .andExpect(jsonPath("$.conexoes", hasSize(1)));
    }

    @Test
    @DisplayName("POST /api/objetivos/gerar sem autenticação deve retornar 401 Unauthorized")
    void deveRetornar401SemAutenticacao() throws Exception {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("Aprender IA", null, null, null, null, null);

        http.perform(post("/api/objetivos/gerar")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "aluno@farol.local")
    @DisplayName("POST /api/objetivos/gerar com título vazio deve responder 400 Bad Request")
    void deveRetornar400ComTituloVazio() throws Exception {
        GerarMapaIaRequestDTO request = new GerarMapaIaRequestDTO("", null, null, null, null, null);

        http.perform(post("/api/objetivos/gerar")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
