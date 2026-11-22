package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.TopicoRequestDTO;
import com.farol.farol_backend.dto.TopicoResponseDTO;
import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Topico;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.TopicoRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TopicoService {
    private final TopicoRepository topicos; private final EtapaRepository etapas;
    public TopicoService(TopicoRepository topicos, EtapaRepository etapas){this.topicos=topicos;this.etapas=etapas;}
    private Etapa etapa(Long id,String email){return etapas.findByIdAndObjetivoUsuarioEmail(id,email).orElseThrow(()->new IllegalArgumentException("Ilha não encontrada."));}
    @Transactional(readOnly=true) public List<TopicoResponseDTO> listar(Long etapaId,String email){etapa(etapaId,email);return topicos.findByEtapaIdOrderByOrdemAsc(etapaId).stream().map(TopicoResponseDTO::new).toList();}
    @Transactional public TopicoResponseDTO criar(Long etapaId,TopicoRequestDTO dto,String email){Etapa e=etapa(etapaId,email);int ordem=dto.ordem()==null?topicos.findByEtapaIdOrderByOrdemAsc(etapaId).size():dto.ordem();return new TopicoResponseDTO(topicos.save(new Topico(e,UUID.randomUUID().toString(),dto.titulo().trim(),dto.descricao(),dto.obrigatorio()==null||dto.obrigatorio(),ordem)));}
    @Transactional public TopicoResponseDTO atualizar(Long etapaId,Long id,TopicoRequestDTO dto,String email){etapa(etapaId,email);Topico t=topicos.findByIdAndEtapaIdAndEtapaObjetivoUsuarioEmail(id,etapaId,email).orElseThrow(()->new IllegalArgumentException("Tópico não encontrado."));t.setTitulo(dto.titulo().trim());t.setDescricao(dto.descricao());if(dto.obrigatorio()!=null)t.setObrigatorio(dto.obrigatorio());if(dto.ordem()!=null)t.setOrdem(dto.ordem());return new TopicoResponseDTO(t);}
    @Transactional public TopicoResponseDTO conclusao(Long etapaId,Long id,boolean concluido,String email){etapa(etapaId,email);Topico t=topicos.findByIdAndEtapaIdAndEtapaObjetivoUsuarioEmail(id,etapaId,email).orElseThrow(()->new IllegalArgumentException("Tópico não encontrado."));t.setConcluido(concluido);return new TopicoResponseDTO(t);}
    @Transactional public void excluir(Long etapaId,Long id,String email){etapa(etapaId,email);Topico t=topicos.findByIdAndEtapaIdAndEtapaObjetivoUsuarioEmail(id,etapaId,email).orElseThrow(()->new IllegalArgumentException("Tópico não encontrado."));topicos.delete(t);}
}
