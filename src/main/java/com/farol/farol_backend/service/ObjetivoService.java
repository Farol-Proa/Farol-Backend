package com.farol.farol_backend.service;

import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.dto.ObjetivoCadastroDTO;
import com.farol.farol_backend.model.PrioridadeObjetivo;
import com.farol.farol_backend.model.OrigemCriacao;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.dto.ObjetivoRespostaDTO;
import java.util.Optional;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class ObjetivoService {

    private final ObjetivoRepository objetivoRepository;
    private final UsuarioRepository usuarioRepository;

    public ObjetivoService(
            ObjetivoRepository objetivoRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.objetivoRepository = objetivoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<ObjetivoRespostaDTO> listarObjetivos(String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        return objetivoRepository.findByUsuarioOrderByOrdemAsc(usuario)
                .stream()
                .map(ObjetivoRespostaDTO::new)
                .toList();
    }

    public ObjetivoRespostaDTO cadastrarObjetivo(ObjetivoCadastroDTO dto, String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        Objetivo objetivo = new Objetivo();

        objetivo.setTitulo(dto.getTitulo());
        objetivo.setDescricao(dto.getDescricao());
        objetivo.setPrazo(dto.getPrazo());

        if (dto.getPrioridade() != null && !dto.getPrioridade().isBlank()) {
            objetivo.setPrioridade(
                    PrioridadeObjetivo.valueOf(dto.getPrioridade().toUpperCase())
            );
        }

        objetivo.setUsuario(usuario);
        objetivo.setStatus(StatusObjetivo.NAO_INICIADO);
        objetivo.setOrigemCriacao(OrigemCriacao.MANUAL);

        objetivo.setOrdem(
                objetivoRepository.findByUsuarioOrderByOrdemAsc(usuario).size()
        );

        Objetivo objetivoSalvo = objetivoRepository.save(objetivo);

        return new ObjetivoRespostaDTO(objetivoSalvo);
    }

    public void excluirObjetivo(Long objetivoId, String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        Objetivo objetivo = objetivoRepository.findById(objetivoId)
                .orElseThrow(() -> new RuntimeException("Objetivo não encontrado"));

        if (!objetivo.getUsuario().getId().equals(usuario.getId())) {
            throw new RuntimeException("Você não tem permissão para excluir este objetivo.");
        }

        objetivoRepository.delete(objetivo);
    }

}