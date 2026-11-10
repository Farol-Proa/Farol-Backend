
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

@Service
public class EtapaService {

    private final EtapaRepository etapaRepository;
    private final ObjetivoRepository objetivoRepository;

    public EtapaService(
            EtapaRepository etapaRepository,
            ObjetivoRepository objetivoRepository
    ) {
        this.etapaRepository = etapaRepository;
        this.objetivoRepository = objetivoRepository;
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
                        new RuntimeException("Objetivo não encontrado.")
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
                        new RuntimeException("Objetivo não encontrado.")
                );

        return etapaRepository
                .findByObjetivoOrderByOrdemAsc(objetivo)
                .stream()
                .map(this::converterParaDTO)
                .toList();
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
                        new RuntimeException("Etapa não encontrada.")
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
                        new RuntimeException("Etapa não encontrada.")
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
                etapa.getAtualizadoEm()
        );
    }


}
