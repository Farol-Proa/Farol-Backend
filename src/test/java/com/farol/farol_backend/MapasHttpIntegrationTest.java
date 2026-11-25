package com.farol.farol_backend;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.security.JwtService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MapasHttpIntegrationTest {
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;
    @Autowired JwtService jwt;
    @Autowired UsuarioRepository usuarios;
    @Autowired ObjetivoRepository objetivos;
    @Autowired EtapaRepository etapas;
    @Autowired JdbcTemplate jdbc;

    private String owner;
    private String other;
    private Long mapId;

    @BeforeEach void setup() {
        owner="maps-"+System.nanoTime()+"@test.invalid";
        other="other-"+System.nanoTime()+"@test.invalid";
        saveUser(owner); saveUser(other);
        Objetivo map=new Objetivo(); map.setTitulo("Mapa inicial"); map.setDescricao("desc");
        map.setUsuario(usuarios.findByEmail(owner).orElseThrow());
        mapId=objetivos.saveAndFlush(map).getId();
    }

    @AfterEach void cleanup() {
        // Each HTTP request commits like a real request; deleting users cascades their test maps.
        jdbc.update("delete from usuarios where email in (?, ?)", owner, other);
    }

    private void saveUser(String email) {
        Usuario u=new Usuario(); u.setNome("Teste");u.setEmail(email);u.setSenhaHash("hash");u.setDataNascimento(LocalDate.of(2000,1,1));u.setStatus(StatusUsuario.ATIVO);u.setEmailVerificado(true);u.setCriadoEm(LocalDateTime.now());u.setAtualizadoEm(LocalDateTime.now());usuarios.saveAndFlush(u);
    }
    private String bearer(String email){return "Bearer "+jwt.gerarToken(email);}
    private String body(Object value)throws Exception{return json.writeValueAsString(value);}
    private long createIsland(String title)throws Exception {
        return createIslandIn(mapId,title);
    }
    private long createIslandIn(long map,String title)throws Exception {
        String response=http.perform(post("/api/objetivos/{id}/etapas",map).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content(body(java.util.Map.of("titulo",title))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }
    private int postTopic(long island,String title,boolean required)throws Exception {
        return http.perform(post("/api/etapas/{id}/topicos",island).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content(body(java.util.Map.of("titulo",title,"obrigatorio",required)))).andReturn().getResponse().getStatus();
    }
    private JsonNode aggregateIsland(long map)throws Exception {
        String response=http.perform(get("/api/objetivos/{id}",map).header("Authorization",bearer(owner)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("etapas").get(0);
    }
    private long createTopic(long island,String title,boolean required)throws Exception {
        String response=http.perform(post("/api/etapas/{id}/topicos",island).header("Authorization",bearer(owner))
                .contentType(MediaType.APPLICATION_JSON).content(body(java.util.Map.of("titulo",title,"obrigatorio",required))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }
    private long createTask(long island,String title,boolean required)throws Exception {
        String response=http.perform(post("/api/etapas/{id}/tarefas",island).header("Authorization",bearer(owner))
                .contentType(MediaType.APPLICATION_JSON).content(body(java.util.Map.of("titulo",title,"obrigatoria",required))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }
    private void topicCompletion(long island,long topic,boolean complete)throws Exception {
        http.perform(patch("/api/etapas/{etapa}/topicos/{id}/progresso",island,topic).header("Authorization",bearer(owner))
                .contentType(MediaType.APPLICATION_JSON).content(body(java.util.Map.of("concluido",complete))))
                .andExpect(status().isOk());
    }
    private void taskCompletion(long task,boolean complete)throws Exception {
        http.perform(patch("/api/tarefas/{id}/conclusao",task).header("Authorization",bearer(owner))
                .contentType(MediaType.APPLICATION_JSON).content(body(java.util.Map.of("concluida",complete))))
                .andExpect(status().isOk());
    }
    private void assertProgress(long map,int percent,boolean complete)throws Exception {
        JsonNode island=aggregateIsland(map);
        org.junit.jupiter.api.Assertions.assertEquals(percent,island.get("progresso").asInt());
        org.junit.jupiter.api.Assertions.assertEquals(complete,island.get("concluida").asBoolean());
    }

    @Test void authIsRequiredAndMapCrudAndOwnershipUseHttp()throws Exception {
        http.perform(get("/api/objetivos")).andExpect(status().isUnauthorized());
        String created=http.perform(post("/api/objetivos").header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Novo mapa\",\"descricao\":\"x\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id=json.readTree(created).get("id").asLong();
        http.perform(get("/api/objetivos/{id}",id).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("Novo mapa"));
        http.perform(get("/api/objetivos").header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$[*].id",hasItem((int)id)));
        http.perform(put("/api/objetivos/{id}",id).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Editado\",\"descricao\":\"y\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("Editado"));
        http.perform(get("/api/objetivos/{id}",id).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());
        http.perform(put("/api/objetivos/{id}",id).header("Authorization",bearer(other)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Roubo\"}" )).andExpect(status().is4xxClientError());
        http.perform(delete("/api/objetivos/{id}",id).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());
        long childA=createIslandIn(id,"Ilha A"), childB=createIslandIn(id,"Ilha B");
        long childTopic=createTopic(childA,"Tópico",true), childTask=createTask(childA,"Tarefa",true);
        http.perform(post("/api/objetivos/{id}/conexoes",id).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origemEtapaId\":"+childA+",\"destinoEtapaId\":"+childB+"}" )).andExpect(status().isCreated());
        http.perform(delete("/api/objetivos/{id}",id).header("Authorization",bearer(owner))).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("select count(*) from objetivos where id = ?",Integer.class,id));
        org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("select count(*) from etapas where id in (?, ?)",Integer.class,childA,childB));
        org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("select count(*) from topicos where id = ?",Integer.class,childTopic));
        org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("select count(*) from tarefas where id = ?",Integer.class,childTask));
        org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("select count(*) from conexoes_etapas where objetivo_id = ?",Integer.class,id));
    }

    @Test void islandsConnectionsPositionsContentTopicsTasksAndProgressPersist()throws Exception {
        long a=createIsland("A"), b=createIsland("B");
        http.perform(get("/api/etapas/{id}",a).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());
        http.perform(get("/api/etapas/{id}",a)).andExpect(status().isUnauthorized());
        http.perform(get("/api/etapas/{id}/topicos",a)).andExpect(status().isUnauthorized());
        http.perform(get("/api/etapas/{id}/tarefas",a)).andExpect(status().isUnauthorized());
        http.perform(get("/api/etapas/{id}/conteudo",a)).andExpect(status().isUnauthorized());
        http.perform(get("/api/objetivos/{id}/conexoes",mapId)).andExpect(status().isUnauthorized());
        http.perform(put("/api/etapas/{id}",a).header("Authorization",bearer(other)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"R\"}" )).andExpect(status().is4xxClientError());
        http.perform(patch("/api/etapas/{id}/posicao",a).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"x\":13.5,\"y\":22.0}" )).andExpect(status().isOk());
        http.perform(get("/api/objetivos/{id}",mapId).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$.etapas[0].posicaoX").value(13.5));

        String content="{\"conteudo\":{\"schemaVersion\":1,\"blocks\":[{\"id\":\"b1\",\"type\":\"paragraph\",\"content\":{\"text\":\"hi\"}}]}}";
        http.perform(put("/api/etapas/{id}/conteudo",a).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content(content)).andExpect(status().isOk());
        http.perform(get("/api/etapas/{id}/conteudo",a).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$.conteudo.blocks[0].id").value("b1"));
        http.perform(put("/api/etapas/{id}/conteudo",a).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"conteudo\":{\"schemaVersion\":1,\"blocks\":[{\"id\":\"x\",\"type\":\"script\",\"content\":{}}]}}" )).andExpect(status().is4xxClientError());
        http.perform(put("/api/etapas/{id}/conteudo",a).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"conteudo\":{\"schemaVersion\":1,\"blocks\":[{\"id\":\"x\",\"type\":\"reference\",\"content\":{\"url\":\"javascript:alert(1)\"}}]}}" )).andExpect(status().is4xxClientError());
        http.perform(put("/api/etapas/{id}/conteudo",a).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"conteudo\":{\"schemaVersion\":1,\"blocks\":\"not-a-list\"}}" )).andExpect(status().is4xxClientError());
        http.perform(get("/api/etapas/{id}/conteudo",a).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$.conteudo.blocks[0].id").value("b1"));

        http.perform(get("/api/objetivos/{id}/etapas",mapId).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$",hasSize(2)));
        http.perform(get("/api/objetivos/{id}",mapId).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());
        http.perform(get("/api/objetivos/{id}/etapas",mapId).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());
        http.perform(put("/api/etapas/{id}",a).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"A editada\",\"descricao\":\"alterada\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("A editada"));
        http.perform(get("/api/etapas/{id}",a).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("A editada"));

        String connection="{\"origemEtapaId\":"+a+",\"destinoEtapaId\":"+b+"}";
        String c=http.perform(post("/api/objetivos/{id}/conexoes",mapId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content(connection)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long connectionId=json.readTree(c).get("id").asLong();
        http.perform(get("/api/objetivos/{id}/conexoes",mapId).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$",hasSize(1)));
        http.perform(post("/api/objetivos/{id}/conexoes",mapId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"origemEtapaId\":"+b+",\"destinoEtapaId\":"+a+"}" )).andExpect(status().is4xxClientError());
        http.perform(post("/api/objetivos/{id}/conexoes",mapId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"origemEtapaId\":"+a+",\"destinoEtapaId\":"+a+"}" )).andExpect(status().is4xxClientError());
        http.perform(post("/api/objetivos/{id}/conexoes",mapId).header("Authorization",bearer(other)).contentType(MediaType.APPLICATION_JSON).content(connection)).andExpect(status().is4xxClientError());
        http.perform(delete("/api/conexoes/{id}",connectionId).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());
        http.perform(post("/api/objetivos").header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Outro mapa\"}"))
                .andExpect(status().isCreated());
        long otherMapId=objetivos.findByUsuarioEmailOrderByOrdemAsc(owner).stream().filter(m->!m.getId().equals(mapId)).findFirst().orElseThrow().getId();
        String foreignIslandBody=http.perform(post("/api/objetivos/{id}/etapas",otherMapId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Ilha externa\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long foreignIslandId=json.readTree(foreignIslandBody).get("id").asLong();
        http.perform(post("/api/objetivos/{id}/conexoes",mapId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"origemEtapaId\":"+a+",\"destinoEtapaId\":"+foreignIslandId+"}" )).andExpect(status().is4xxClientError());
        http.perform(get("/api/objetivos/{id}/conexoes",mapId).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$",hasSize(1)));
        http.perform(delete("/api/conexoes/{id}",connectionId).header("Authorization",bearer(owner))).andExpect(status().isNoContent());

        String topic=http.perform(post("/api/etapas/{id}/topicos",a).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"T\",\"obrigatorio\":true}" )).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode t=json.readTree(topic);long topicId=t.get("id").asLong();String stableKey=t.get("chave").asText();
        http.perform(put("/api/etapas/{etapa}/topicos/{id}",a,topicId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"T editado\",\"obrigatorio\":true}" )).andExpect(status().isOk()).andExpect(jsonPath("$.chave").value(stableKey));
        http.perform(patch("/api/etapas/{etapa}/topicos/{id}/progresso",a,topicId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"concluido\":true}" )).andExpect(status().isOk());
        http.perform(patch("/api/etapas/{etapa}/topicos/{id}/progresso",a,topicId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"concluido\":false}" )).andExpect(status().isOk());
        http.perform(get("/api/etapas/{id}/topicos",a).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$",hasSize(1)));
        http.perform(get("/api/etapas/{id}/topicos",a).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());
        http.perform(put("/api/etapas/{etapa}/topicos/{id}",a,topicId).header("Authorization",bearer(other)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"inválido\"}" )).andExpect(status().is4xxClientError());
        http.perform(patch("/api/etapas/{etapa}/topicos/{id}/progresso",a,topicId).header("Authorization",bearer(other)).contentType(MediaType.APPLICATION_JSON).content("{\"concluido\":true}" )).andExpect(status().is4xxClientError());
        http.perform(delete("/api/etapas/{etapa}/topicos/{id}",a,topicId).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());

        String task=http.perform(post("/api/etapas/{id}/tarefas",a).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Task\",\"obrigatoria\":true,\"prazo\":\"2027-01-01T12:00:00\"}" )).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long taskId=json.readTree(task).get("id").asLong();
        http.perform(patch("/api/tarefas/{id}/conclusao",taskId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"concluida\":true}" )).andExpect(status().isOk());
        http.perform(patch("/api/tarefas/{id}/conclusao",taskId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"concluida\":false}" )).andExpect(status().isOk());
        http.perform(put("/api/tarefas/{id}",taskId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Updated\",\"descricao\":\"d\",\"obrigatoria\":false}" )).andExpect(status().isOk()).andExpect(jsonPath("$.obrigatoria").value(false));
        http.perform(patch("/api/tarefas/{id}/prazo",taskId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content("{\"prazo\":\"2027-02-03T10:30:00\"}" )).andExpect(status().isOk());
        http.perform(get("/api/etapas/{id}/tarefas",a).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$[0].titulo").value("Updated"));
        http.perform(put("/api/tarefas/{id}",taskId).header("Authorization",bearer(other)).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"roubo\"}" )).andExpect(status().is4xxClientError());
        http.perform(patch("/api/tarefas/{id}/conclusao",taskId).header("Authorization",bearer(other)).contentType(MediaType.APPLICATION_JSON).content("{\"concluida\":true}" )).andExpect(status().is4xxClientError());
        http.perform(delete("/api/tarefas/{id}",taskId).header("Authorization",bearer(other))).andExpect(status().is4xxClientError());
        JsonNode aggregateTask=aggregateIsland(mapId).get("tarefas").get(0);
        org.junit.jupiter.api.Assertions.assertFalse(aggregateTask.get("obrigatoria").asBoolean());
        org.junit.jupiter.api.Assertions.assertEquals("2027-02-03T10:30:00",aggregateTask.get("prazo").asText());
        http.perform(get("/api/objetivos/{id}",mapId).header("Authorization",bearer(owner))).andExpect(status().isOk()).andExpect(jsonPath("$.etapas[0].progresso").value(0)).andExpect(jsonPath("$.etapas[0].concluida").value(false));
        http.perform(delete("/api/tarefas/{id}",taskId).header("Authorization",bearer(owner))).andExpect(status().isNoContent());
        http.perform(post("/api/objetivos/{id}/conexoes",mapId).header("Authorization",bearer(owner)).contentType(MediaType.APPLICATION_JSON).content(connection)).andExpect(status().isCreated());
        http.perform(delete("/api/etapas/{etapaId}",a).header("Authorization",bearer(owner))).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("select count(*) from topicos where id = ?",Integer.class,topicId));
        org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("select count(*) from conexoes_etapas where objetivo_id = ? and (origem_etapa_id = ? or destino_etapa_id = ?)",Integer.class,mapId,a,a));
        http.perform(get("/api/etapas/{id}",a).header("Authorization",bearer(owner))).andExpect(status().is4xxClientError());
    }

    @Test void aggregateProgressTracksMandatoryAndOptionalRequirements()throws Exception {
        long island=createIsland("Progressão");
        assertProgress(mapId,100,true);

        long requiredTopic=createTopic(island,"Obrigatório",true);
        assertProgress(mapId,0,false);
        topicCompletion(island,requiredTopic,true);
        assertProgress(mapId,100,true);

        long requiredTask=createTask(island,"Tarefa obrigatória",true);
        assertProgress(mapId,50,false);
        topicCompletion(island,requiredTopic,false);
        assertProgress(mapId,0,false);
        topicCompletion(island,requiredTopic,true);
        assertProgress(mapId,50,false);
        taskCompletion(requiredTask,true);
        assertProgress(mapId,100,true);

        long optionalTopic=createTopic(island,"Opcional",false);
        long optionalTask=createTask(island,"Tarefa opcional",false);
        assertProgress(mapId,100,true);
        topicCompletion(island,requiredTopic,false);
        assertProgress(mapId,50,false);
        taskCompletion(requiredTask,false);
        assertProgress(mapId,0,false);
        topicCompletion(island,requiredTopic,true);
        taskCompletion(requiredTask,true);
        assertProgress(mapId,100,true);

        long addedRequirement=createTopic(island,"Novo requisito",true);
        assertProgress(mapId,67,false);
        http.perform(delete("/api/etapas/{etapa}/topicos/{id}",island,addedRequirement).header("Authorization",bearer(owner))).andExpect(status().isNoContent());
        assertProgress(mapId,100,true);
        http.perform(delete("/api/etapas/{etapa}/topicos/{id}",island,optionalTopic).header("Authorization",bearer(owner))).andExpect(status().isNoContent());
        http.perform(delete("/api/tarefas/{id}",optionalTask).header("Authorization",bearer(owner))).andExpect(status().isNoContent());
        assertProgress(mapId,100,true);
    }
}


