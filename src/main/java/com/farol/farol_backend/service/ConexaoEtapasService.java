package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.ConexaoRequestDTO;
import com.farol.farol_backend.dto.ConexaoResponseDTO;
import com.farol.farol_backend.model.ConexaoEtapas;
import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.repository.ConexaoEtapasRepository;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.ObjetivoRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConexaoEtapasService {
    private final ConexaoEtapasRepository conexoes;
    private final EtapaRepository etapas;
    private final ObjetivoRepository objetivos;

    public ConexaoEtapasService(ConexaoEtapasRepository conexoes, EtapaRepository etapas, ObjetivoRepository objetivos) {
        this.conexoes = conexoes; this.etapas = etapas; this.objetivos = objetivos;
    }

    @Transactional(readOnly = true)
    public List<ConexaoResponseDTO> listar(Long objetivoId, String email) {
        objetivos.findByIdAndUsuarioEmail(objetivoId, email).orElseThrow(() -> new IllegalArgumentException("Mapa não encontrado."));
        return conexoes.findByObjetivoId(objetivoId).stream().map(ConexaoResponseDTO::new).toList();
    }

    @Transactional
    public ConexaoResponseDTO criar(Long objetivoId, ConexaoRequestDTO dto, String email) {
        if (dto.origemEtapaId().equals(dto.destinoEtapaId())) throw new IllegalArgumentException("Uma ilha não pode se conectar a si mesma.");
        Objetivo objetivo = objetivos.findByIdAndUsuarioEmail(objetivoId, email).orElseThrow(() -> new IllegalArgumentException("Mapa não encontrado."));
        Etapa a = etapas.findByIdAndObjetivoUsuarioEmail(dto.origemEtapaId(), email).orElseThrow(() -> new IllegalArgumentException("Ilha não encontrada."));
        Etapa b = etapas.findByIdAndObjetivoUsuarioEmail(dto.destinoEtapaId(), email).orElseThrow(() -> new IllegalArgumentException("Ilha não encontrada."));
        if (!a.getObjetivo().getId().equals(objetivoId) || !b.getObjetivo().getId().equals(objetivoId)) throw new IllegalArgumentException("As ilhas devem pertencer ao mesmo mapa.");
        long low = Math.min(a.getId(), b.getId()), high = Math.max(a.getId(), b.getId());
        if (conexoes.existsByObjetivoIdAndOrigemIdAndDestinoId(objetivoId, low, high)) throw new IllegalArgumentException("Essa conexão já existe.");
        return new ConexaoResponseDTO(conexoes.save(new ConexaoEtapas(objetivo, etapas.getReferenceById(low), etapas.getReferenceById(high))));
    }

    @Transactional
    public void excluir(Long id, String email) {
        ConexaoEtapas c = conexoes.findByIdAndObjetivoUsuarioEmail(id, email).orElseThrow(() -> new IllegalArgumentException("Conexão não encontrada."));
        conexoes.delete(c);
    }
}
