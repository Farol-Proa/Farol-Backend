package com.farol.farol_backend.integration;

import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.StatusEtapa;
import com.farol.farol_backend.model.StatusUsuario;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class TarefaPrazoApiIntegrationTest {
    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ObjetivoRepository objetivoRepository;

    @Autowired
    private EtapaRepository etapaRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void configurarMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void criaConsultaAtualizaEApagaPrazoPeloContratoHttp() throws Exception {
        String email = "prazo-" + UUID.randomUUID() + "@farol.test";
        Long etapaId = criarEtapaPara(email);
        var autenticacao = SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(token -> token.subject(email));

        MvcResult criacao = mockMvc.perform(post("/api/etapas/{etapaId}/tarefas", etapaId)
                        .with(autenticacao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Entregar atividade","prazo":"2026-11-20"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String respostaCriacao = criacao.getResponse().getContentAsString();
        Long tarefaId = extrairId(respostaCriacao);
        assertTrue(respostaCriacao.contains("\"prazo\":\"2026-11-20\""));

        MvcResult consulta = mockMvc.perform(get("/api/etapas/{etapaId}/tarefas", etapaId)
                        .with(autenticacao))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(consulta.getResponse().getContentAsString().contains("\"prazo\":\"2026-11-20\""));

        MvcResult atualizacao = mockMvc.perform(patch("/api/tarefas/{id}/prazo", tarefaId)
                        .with(autenticacao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prazo":"2026-11-21"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(atualizacao.getResponse().getContentAsString().contains("\"prazo\":\"2026-11-21\""));

        MvcResult conclusao = mockMvc.perform(patch("/api/tarefas/{id}/conclusao", tarefaId)
                        .with(autenticacao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"concluida":true}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(conclusao.getResponse().getContentAsString().contains("\"concluida\":true"));

        MvcResult limpeza = mockMvc.perform(patch("/api/tarefas/{id}/prazo", tarefaId)
                        .with(autenticacao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"prazo":null}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String respostaLimpeza = limpeza.getResponse().getContentAsString();
        assertTrue(respostaLimpeza.contains("\"prazo\":null"));
        assertTrue(respostaLimpeza.contains("\"concluida\":true"));
    }

    private Long extrairId(String json) {
        Matcher matcher = Pattern.compile("\\\"id\\\"\\s*:\\s*(\\d+)").matcher(json);
        assertTrue(matcher.find(), "A resposta da tarefa deve incluir o id.");
        return Long.valueOf(matcher.group(1));
    }

    private Long criarEtapaPara(String email) {
        LocalDateTime agora = LocalDateTime.now();
        Usuario usuario = new Usuario();
        usuario.setNome("Teste integração prazo");
        usuario.setEmail(email);
        usuario.setSenhaHash("hash-de-teste");
        usuario.setDataNascimento(LocalDate.of(2000, 1, 1));
        usuario.setStatus(StatusUsuario.ATIVO);
        usuario.setEmailVerificado(true);
        usuario.setCriadoEm(agora);
        usuario.setAtualizadoEm(agora);
        usuario = usuarioRepository.save(usuario);

        Objetivo objetivo = new Objetivo();
        objetivo.setTitulo("Objetivo de teste");
        objetivo.setUsuario(usuario);
        objetivo = objetivoRepository.save(objetivo);

        Etapa etapa = new Etapa();
        etapa.setTitulo("Etapa de teste");
        etapa.setObjetivo(objetivo);
        etapa.setStatus(StatusEtapa.NAO_INICIADA);
        return etapaRepository.save(etapa).getId();
    }
}