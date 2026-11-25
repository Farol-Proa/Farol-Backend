package com.farol.farol_backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.security.JwtService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.flywaydb.core.Flyway;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotasHttpIntegrationTest {
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;
    @Autowired JwtService jwt;
    @Autowired UsuarioRepository usuarios;
    @Autowired ObjetivoRepository objetivos;
    @Autowired EtapaRepository etapas;
    @Autowired JdbcTemplate jdbc;
    @Autowired Flyway flyway;

    private String email;
    private String outroEmail;
    private Long mapaId;
    private Long ilhaId;

    @BeforeEach void preparar() {
        email = "nota-" + System.nanoTime() + "@test.invalid";
        outroEmail = "outro-" + System.nanoTime() + "@test.invalid";
        salvarUsuario(email);
        salvarUsuario(outroEmail);
        Objetivo mapa = new Objetivo();
        mapa.setTitulo("Mapa notas");
        mapa.setUsuario(usuarios.findByEmail(email).orElseThrow());
        mapaId = objetivos.saveAndFlush(mapa).getId();
        Etapa ilha = new Etapa();
        ilha.setTitulo("Ilha notas");
        ilha.setObjetivo(objetivos.findById(mapaId).orElseThrow());
        ilhaId = etapas.saveAndFlush(ilha).getId();
    }

    private void salvarUsuario(String address) {
        Usuario u = new Usuario();
        u.setNome("Teste"); u.setEmail(address); u.setSenhaHash("hash");
        u.setDataNascimento(LocalDate.of(2000, 1, 1)); u.setStatus(StatusUsuario.ATIVO);
        u.setEmailVerificado(true);
        u.setCriadoEm(LocalDateTime.now()); u.setAtualizadoEm(LocalDateTime.now());
        usuarios.saveAndFlush(u);
    }
    private String bearer(String address) { return "Bearer " + jwt.gerarToken(address); }
    private String criarBody(String title, String content, String association) {
        return "{\"titulo\":\"" + title + "\",\"conteudo\":" + content + association + "}";
    }
    private long criarNota(String title, String content, String association) throws Exception {
        String response = http.perform(post("/api/notas").header("Authorization", bearer(email))
                .contentType(MediaType.APPLICATION_JSON).content(criarBody(title, content, association)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.versaoConteudo").value(1))
                .andExpect(jsonPath("$.revisao").value(0)).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }

    @AfterEach void limpar() { jdbc.update("delete from usuarios where email in (?, ?)", email, outroEmail); }

    @Test void crudPrivadoFiltragemEControleDeRevisaoPersistem() throws Exception {
        long id = criarNota("Independente", "[]", ",\"objetivoId\":null,\"etapaId\":null");
        http.perform(get("/api/notas/{id}", id).header("Authorization", bearer(email)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.conteudo").isArray())
                .andExpect(jsonPath("$.conteudo").isEmpty()).andExpect(jsonPath("$.criadoEm").value(org.hamcrest.Matchers.endsWith("Z")));
        http.perform(get("/api/notas").header("Authorization", bearer(email))).andExpect(status().isOk()).andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)));
        http.perform(get("/api/notas/{id}", id).header("Authorization", bearer(outroEmail))).andExpect(status().isNotFound());
        http.perform(get("/api/notas/{id}", id)).andExpect(status().isUnauthorized());

        String update = "{\"titulo\":\"Editada\",\"conteudo\":[{\"type\":\"paragraph\",\"content\":[] }],\"objetivoId\":null,\"etapaId\":null,\"revisao\":0}";
        String response = http.perform(put("/api/notas/{id}", id).header("Authorization", bearer(email))
                .contentType(MediaType.APPLICATION_JSON).content(update)).andExpect(status().isOk())
                .andExpect(jsonPath("$.revisao").value(1)).andReturn().getResponse().getContentAsString();
        JsonNode saved = json.readTree(response);
        http.perform(get("/api/notas/{id}", id).header("Authorization", bearer(email)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("Editada"))
                .andExpect(jsonPath("$.conteudo[0].type").value("paragraph"));
        http.perform(put("/api/notas/{id}", id).header("Authorization", bearer(email)).contentType(MediaType.APPLICATION_JSON)
                .content(update)).andExpect(status().isConflict());
        http.perform(delete("/api/notas/{id}", id).header("Authorization", bearer(outroEmail))).andExpect(status().isNotFound());
        http.perform(delete("/api/notas/{id}", id).header("Authorization", bearer(email))).andExpect(status().isNoContent());
        http.perform(get("/api/notas/{id}", id).header("Authorization", bearer(email))).andExpect(status().isNotFound());
    }

    @Test void associaFiltraEAplicaRetencaoPorMapaEIlha() throws Exception {
        criarNota("Mapa", "[]", ",\"objetivoId\":" + mapaId + ",\"etapaId\":null");
        criarNota("Ilha", "[]", ",\"objetivoId\":null,\"etapaId\":" + ilhaId);
        long independente = criarNota("Livre", "[]", ",\"objetivoId\":null,\"etapaId\":null");
        http.perform(get("/api/notas").param("objetivoId", mapaId.toString()).header("Authorization", bearer(email)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(2)));
        http.perform(get("/api/notas").param("etapaId", ilhaId.toString()).header("Authorization", bearer(email)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)));
        http.perform(post("/api/notas").header("Authorization", bearer(email)).contentType(MediaType.APPLICATION_JSON)
                .content(criarBody("Inválida", "[]", ",\"objetivoId\":" + mapaId + ",\"etapaId\":" + ilhaId)))
                .andExpect(status().isBadRequest());
        http.perform(post("/api/notas").header("Authorization", bearer(outroEmail)).contentType(MediaType.APPLICATION_JSON)
                .content(criarBody("Mapa alheio", "[]", ",\"objetivoId\":" + mapaId + ",\"etapaId\":null")))
                .andExpect(status().isNotFound());

        http.perform(delete("/api/objetivos/{id}", mapaId).header("Authorization", bearer(email))).andExpect(status().isNoContent());
        assertEquals(1, jdbc.queryForObject("select count(*) from notas where id = ?", Integer.class, independente));
        assertEquals(1, jdbc.queryForObject("select count(*) from notas where usuario_id = (select id from usuarios where email = ?) ", Integer.class, email));
    }

    @Test void flywayV4ESchemaFisicoEstaoAplicadosNoBancoFarol() {
        assertEquals("farol_test", jdbc.queryForObject("select database()", String.class));
        var versions = java.util.Arrays.stream(flyway.info().all()).map(info -> info.getVersion().getVersion()).toList();
        assertTrue(versions.containsAll(java.util.List.of("1", "2", "3", "4")), versions.toString());
        for (String version : java.util.List.of("1", "2", "3", "4"))
            assertTrue(jdbc.queryForObject("select count(*) from flyway_schema_history where success = 1 and version = ?", Integer.class, version) >= 1, "V" + version + " ausente no histórico");
        assertEquals(1, jdbc.queryForObject("select count(*) from information_schema.tables where table_schema = database() and table_name = 'notas' and engine = 'InnoDB'", Integer.class));
        assertEquals(3, jdbc.queryForObject("select count(*) from information_schema.table_constraints where constraint_schema = database() and table_name = 'notas' and constraint_type = 'FOREIGN KEY'", Integer.class));
        assertEquals(3, jdbc.queryForObject("select count(*) from information_schema.referential_constraints where constraint_schema = database() and table_name = 'notas' and delete_rule = 'CASCADE'", Integer.class));
        assertEquals(1, jdbc.queryForObject("select count(*) from information_schema.table_constraints where constraint_schema = database() and table_name = 'notas' and constraint_name = 'chk_notas_vinculo' and constraint_type = 'CHECK'", Integer.class));
        assertEquals(4, jdbc.queryForObject("select count(distinct index_name) from information_schema.statistics where table_schema = database() and table_name = 'notas' and index_name in ('PRIMARY','idx_notas_usuario_criado','idx_notas_objetivo_criado','idx_notas_etapa_criado')", Integer.class));
        assertEquals("varchar(200)", jdbc.queryForObject("select column_type from information_schema.columns where table_schema = database() and table_name = 'notas' and column_name = 'titulo'", String.class));
        assertEquals("json", jdbc.queryForObject("select data_type from information_schema.columns where table_schema = database() and table_name = 'notas' and column_name = 'conteudo_json'", String.class));
        assertEquals("bigint unsigned", jdbc.queryForObject("select column_type from information_schema.columns where table_schema = database() and table_name = 'notas' and column_name = 'usuario_id'", String.class));
        assertEquals("int unsigned", jdbc.queryForObject("select column_type from information_schema.columns where table_schema = database() and table_name = 'notas' and column_name = 'versao_conteudo'", String.class));
        assertEquals("bigint unsigned", jdbc.queryForObject("select column_type from information_schema.columns where table_schema = database() and table_name = 'notas' and column_name = 'revisao'", String.class));
        assertEquals("YES", jdbc.queryForObject("select is_nullable from information_schema.columns where table_schema = database() and table_name = 'notas' and column_name = 'objetivo_id'", String.class));
        assertEquals("YES", jdbc.queryForObject("select is_nullable from information_schema.columns where table_schema = database() and table_name = 'notas' and column_name = 'etapa_id'", String.class));
    }
}
