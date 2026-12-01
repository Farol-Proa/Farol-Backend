package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.MapaArvoreDTO;
import com.farol.farol_backend.dto.PosicaoIlhaDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class MapaArvoreService {
    private final ObjetivoRepository objetivos; private final EtapaRepository etapas; private final TarefaRepository tarefas;
    private final TopicoRepository topicos; private final ConexaoEtapasRepository conexoes;
    private final ObjectMapper mapper;
    public MapaArvoreService(ObjetivoRepository o, EtapaRepository e, TarefaRepository t, TopicoRepository p, ConexaoEtapasRepository c, ObjectMapper mapper){objetivos=o;etapas=e;tarefas=t;topicos=p;conexoes=c;this.mapper=mapper;}
    @Transactional(readOnly=true)
    public List<MapaArvoreDTO> listar(String email){return objetivos.findByUsuarioEmailOrderByOrdemAsc(email).stream().map(o->{
        List<MapaArvoreDTO.Ilha> ilhas=etapas.findByObjetivoOrderByOrdemAsc(o).stream().map(e->{
            List<Tarefa> ts=tarefas.findByEtapa_IdOrderByOrdemAsc(e.getId()); List<Topico> ps=topicos.findByEtapaIdOrderByOrdemAsc(e.getId());
            long total=ts.stream().filter(Tarefa::getObrigatoria).count()+ps.stream().filter(Topico::getObrigatorio).count();
            long done=ts.stream().filter(t->Boolean.TRUE.equals(t.getObrigatoria())&&Boolean.TRUE.equals(t.getConcluida())).count()+ps.stream().filter(p->Boolean.TRUE.equals(p.getObrigatorio())&&Boolean.TRUE.equals(p.getConcluido())).count();
            ProgressoIlha.Resultado progresso=ProgressoIlha.calcular(total,done);
            return new MapaArvoreDTO.Ilha(e.getId(),e.getTitulo(),e.getDescricao(),e.getOrdem(),e.getPosicaoX(),e.getPosicaoY(),lerConteudo(e.getConteudo()),progresso.concluida(),progresso.percentual(),
              ts.stream().map(t->new MapaArvoreDTO.Tarefa(t.getId(),t.getTitulo(),t.getDescricao(),t.getConcluida(),t.getObrigatoria(),t.getOrigemCriacao().name(),t.getPrazo(),t.getOrdem())).toList(),
              ps.stream().map(p->new MapaArvoreDTO.Topico(p.getId(),p.getChave(),p.getTitulo(),p.getDescricao(),p.getConcluido(),p.getObrigatorio(),p.getOrdem())).toList());
        }).toList();
        List<MapaArvoreDTO.Conexao> cs=conexoes.findByObjetivoId(o.getId()).stream().map(c->new MapaArvoreDTO.Conexao(c.getId(),c.getOrigem().getId(),c.getDestino().getId())).toList();
        var destinoFinal = new MapaArvoreDTO.DestinoFinal(o.getDestinoFinalX(), o.getDestinoFinalY(), o.getDestinoFinalEtapaId());
        return new MapaArvoreDTO(o.getId(),o.getTitulo(),o.getDescricao(),o.getStatus().name(),o.getPrazo(),o.getPrioridade().name(),ilhas,cs,destinoFinal);
    }).toList();}
    @Transactional(readOnly=true)
    public MapaArvoreDTO buscar(Long id,String email){return listar(email).stream().filter(m->m.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Mapa não encontrado."));}

    @Transactional
    public void posicionarDestinoFinal(Long id, PosicaoIlhaDTO posicao, String email) {
        Objetivo mapa = mapaDoUsuario(id, email);
        if (!Double.isFinite(posicao.x()) || !Double.isFinite(posicao.y())) {
            throw new IllegalArgumentException("Coordenadas inválidas.");
        }
        mapa.posicionarDestinoFinal(posicao.x(), posicao.y());
    }

    @Transactional
    public void conectarDestinoFinal(Long id, Long etapaId, String email) {
        Objetivo mapa = mapaDoUsuario(id, email);
        if (etapaId != null && !etapas.existsByIdAndObjetivoId(etapaId, id)) {
            throw new IllegalArgumentException("Ilha não encontrada neste mapa.");
        }
        mapa.setDestinoFinalEtapaId(etapaId);
    }

    private Objetivo mapaDoUsuario(Long id, String email) {
        return objetivos.findByIdAndUsuarioEmail(id, email)
                .orElseThrow(() -> new IllegalArgumentException("Mapa não encontrado."));
    }
    private tools.jackson.databind.JsonNode lerConteudo(String json){try{return json==null?null:mapper.readTree(json);}catch(Exception ex){throw new IllegalStateException("Conteúdo estruturado armazenado está inválido.");}}
}
