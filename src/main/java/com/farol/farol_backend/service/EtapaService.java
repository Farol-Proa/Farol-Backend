
package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.EtapaCadastroDTO;
import com.farol.farol_backend.dto.EtapaRespostaDTO;
import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.StatusEtapa;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.ObjetivoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.farol.farol_backend.dto.PosicaoIlhaDTO;
import com.farol.farol_backend.dto.ConteudoIlhaDTO;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class EtapaService {

    private final EtapaRepository etapaRepository;
    private final ObjetivoRepository objetivoRepository;
    private final ObjectMapper objectMapper;

    public EtapaService(
            EtapaRepository etapaRepository,
            ObjetivoRepository objetivoRepository,
            ObjectMapper objectMapper
    ) {
        this.etapaRepository = etapaRepository;
        this.objetivoRepository = objetivoRepository;
        this.objectMapper = objectMapper;
    }


    @Transactional
    public EtapaRespostaDTO cadastrarEtapa(
            Long objetivoId,
            EtapaCadastroDTO dto,
            String email
    ) {
        Objetivo objetivo = objetivoRepository
                .findByIdAndUsuarioEmail(objetivoId, email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Objetivo nÃƒÂ£o encontrado.")
                );

        Etapa etapa = new Etapa();

        etapa.setObjetivo(objetivo);
        etapa.setTitulo(dto.getTitulo());
        etapa.setDescricao(dto.getDescricao());

        if (dto.getOrdem() != null) {
            etapa.setOrdem(dto.getOrdem());
        } else {
            etapa.setOrdem(
                    etapaRepository.findByObjetivoOrderByOrdemAsc(objetivo).size()
            );
        }

        if (dto.getStatus() != null) {
            etapa.setStatus(dto.getStatus());
        }

        etapa.setPrazo(dto.getPrazo());

        Etapa etapaSalva = etapaRepository.save(etapa);

        return converterParaDTO(etapaSalva);
    }


    @Transactional(readOnly = true)
    public List<EtapaRespostaDTO> listarEtapas(
            Long objetivoId,
            String email
    ) {
        Objetivo objetivo = objetivoRepository
                .findByIdAndUsuarioEmail(objetivoId, email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Objetivo nÃƒÂ£o encontrado.")
                );

        return etapaRepository
                .findByObjetivoOrderByOrdemAsc(objetivo)
                .stream()
                .map(this::converterParaDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public EtapaRespostaDTO buscarEtapa(Long etapaId, String email) {
        Etapa etapa = etapaRepository.findByIdAndObjetivoUsuarioEmail(etapaId, email)
                .orElseThrow(() -> new IllegalArgumentException("Ilha nÃ£o encontrada."));
        return converterParaDTO(etapa);
    }


    @Transactional
    public EtapaRespostaDTO atualizarEtapa(
            Long etapaId,
            EtapaCadastroDTO dto,
            String email
    ) {
        Etapa etapa = etapaRepository
                .findByIdAndObjetivoUsuarioEmail(etapaId, email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Etapa nÃƒÂ£o encontrada.")
                );

        if (dto.getTitulo() != null) {
            etapa.setTitulo(dto.getTitulo());
        }

        if (dto.getDescricao() != null) {
            etapa.setDescricao(dto.getDescricao());
        }

        if (dto.getOrdem() != null) {
            etapa.setOrdem(dto.getOrdem());
        }

        if (dto.getStatus() != null) {
            etapa.setStatus(dto.getStatus());
        }

        etapa.setPrazo(dto.getPrazo());

        Etapa etapaAtualizada = etapaRepository.save(etapa);

        return converterParaDTO(etapaAtualizada);
    }

    @Transactional
    public void excluirEtapa(Long etapaId, String email) {

        Etapa etapa = etapaRepository
                .findByIdAndObjetivoUsuarioEmail(etapaId, email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Etapa nÃƒÂ£o encontrada.")
                );

        etapaRepository.delete(etapa);
    }

    private EtapaRespostaDTO converterParaDTO(Etapa etapa) {
        return new EtapaRespostaDTO(
                etapa.getId(),
                etapa.getObjetivo().getId(),
                etapa.getTitulo(),
                etapa.getDescricao(),
                etapa.getOrdem(),
                etapa.getStatus(),
                etapa.getPrazo(),
                etapa.getCriadoEm(),
                etapa.getAtualizadoEm(),
                etapa.getPosicaoX(), etapa.getPosicaoY(), etapa.getConteudo()
        );
    }

    @Transactional
    public EtapaRespostaDTO atualizarPosicao(Long id, PosicaoIlhaDTO dto, String email) {
        if (!Double.isFinite(dto.x()) || !Double.isFinite(dto.y())) throw new IllegalArgumentException("Coordenadas invÃƒÂ¡lidas.");
        Etapa e=etapaRepository.findByIdAndObjetivoUsuarioEmail(id,email).orElseThrow(()->new IllegalArgumentException("Ilha nÃƒÂ£o encontrada."));
        e.setPosicaoX(dto.x()); e.setPosicaoY(dto.y()); return converterParaDTO(e);
    }

    @Transactional(readOnly=true)
    public ConteudoIlhaDTO conteudo(Long id,String email) {
        Etapa e=etapaRepository.findByIdAndObjetivoUsuarioEmail(id,email).orElseThrow(()->new IllegalArgumentException("Ilha nÃƒÂ£o encontrada."));
        try { return new ConteudoIlhaDTO(e.getConteudo()==null?null:objectMapper.readTree(e.getConteudo())); }
        catch(Exception ex){ throw new IllegalStateException("ConteÃƒÂºdo armazenado invÃƒÂ¡lido."); }
    }

    @Transactional
    public ConteudoIlhaDTO salvarConteudo(Long id,ConteudoIlhaDTO dto,String email) {
        Etapa e=etapaRepository.findByIdAndObjetivoUsuarioEmail(id,email).orElseThrow(()->new IllegalArgumentException("Ilha nÃƒÂ£o encontrada."));
        JsonNode json=dto.conteudo(); validarConteudo(json);
        e.setConteudo(json.toString()); return new ConteudoIlhaDTO(json);
    }

    private void validarConteudo(JsonNode json) {
        if(json==null||!json.isObject()||json.path("schemaVersion").asInt(-1)!=1||!json.path("blocks").isArray()) throw new IllegalArgumentException("ConteÃƒÂºdo deve ter schemaVersion 1 e uma lista blocks.");
        java.util.Set<String> ids=new java.util.HashSet<>(); java.util.Set<String> tipos=java.util.Set.of("paragraph","heading","list","callout","code","reference");
        for(JsonNode b:json.path("blocks")) {
            String id=b.path("id").asText(""); String type=b.path("type").asText("");
            if(id.isBlank()||!ids.add(id)||!tipos.contains(type)||!b.path("content").isObject()) throw new IllegalArgumentException("Bloco invÃƒÂ¡lido: informe id ÃƒÂºnico, tipo aceito e content objeto.");
            if(type.equals("reference")) { String url=b.path("content").path("url").asText(""); if(!url.matches("https?://[^\\s]+")) throw new IllegalArgumentException("ReferÃƒÂªncias externas devem usar http ou https."); }
        }
    }


}
