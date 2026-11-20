package com.farol.farol_backend.integration;

import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

@SpringBootTest
@Transactional
class ObjetivoArvoreApiIntegrationTest {
    @Autowired private WebApplicationContext context;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ObjetivoRepository objetivoRepository;
    @Autowired private EtapaRepository etapaRepository;
    @Autowired private TarefaRepository tarefaRepository;
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void retornaSomenteArvoreDoUsuarioComStatusEPrazoDasTarefas() throws Exception {
        String email = "arvore-" + UUID.randomUUID() + "@farol.test";
        criarTarefa(email, LocalDate.of(2026, 11, 20));
        criarTarefa("outro-" + UUID.randomUUID() + "@farol.test", null);
        var autenticacao = SecurityMockMvcRequestPostProcessors.jwt().jwt(token -> token.subject(email));

        mockMvc.perform(get("/api/objetivos/arvore").with(autenticacao).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].etapas[0].tarefas[0].status").value("NAO_INICIADA"))
                .andExpect(jsonPath("$[0].etapas[0].tarefas[0].concluida").value(false))
                .andExpect(jsonPath("$[0].etapas[0].tarefas[0].prazo").value("2026-11-20"))
                .andExpect(jsonPath("$[1]").doesNotExist());
    }

    private void criarTarefa(String email, LocalDate prazo) {
        LocalDateTime agora = LocalDateTime.now();
        Usuario usuario = new Usuario();
        usuario.setNome("Usuário de teste");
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
        etapa.setStatus(StatusEtapa.EM_ANDAMENTO);
        etapa = etapaRepository.save(etapa);

        Tarefa tarefa = new Tarefa();
        tarefa.setTitulo("Tarefa de teste");
        tarefa.setEtapa(etapa);
        tarefa.setPrazo(prazo);
        tarefaRepository.save(tarefa);
    }
}