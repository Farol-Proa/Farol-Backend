package com.farol.farol_backend.service;

import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.ai.PlanoLimiteService;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.dto.ObjetivoCadastroDTO;
import com.farol.farol_backend.model.PrioridadeObjetivo;
import com.farol.farol_backend.model.OrigemCriacao;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.dto.ObjetivoRespostaDTO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class ObjetivoService {

    private final ObjetivoRepository objetivoRepository;
    private final UsuarioRepository usuarioRepository;
    private final PlanoLimiteService planoLimiteService;

    public ObjetivoService(
            ObjetivoRepository objetivoRepository,
            UsuarioRepository usuarioRepository,
            PlanoLimiteService planoLimiteService
    ) {
        this.objetivoRepository = objetivoRepository;
        this.usuarioRepository = usuarioRepository;
        this.planoLimiteService = planoLimiteService;
    }

    public List<ObjetivoRespostaDTO> listarObjetivos(String email) {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        return objetivoRepository.findByUsuarioOrderByOrdemAsc(usuario)
                .stream()
                .map(ObjetivoRespostaDTO::new)
                .toList();
    }

    @Transactional
    public ObjetivoRespostaDTO cadastrarObjetivo(ObjetivoCadastroDTO dto, String email) {
        // Bloqueio pessimista por linha do usuário para serializar requisições simultâneas
        Usuario usuario = usuarioRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        if (!usuario.isEmailVerificado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Confirme seu e-mail antes de cadastrar objetivos.");
        }

        // Validação compartilhada de limites de mapas ativos
        planoLimiteService.validarLimiteParaCriacao(usuario);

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
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado"));

        Objetivo objetivo = objetivoRepository.findById(objetivoId)
                .orElseThrow(() -> new IllegalArgumentException("Objetivo não encontrado"));

        if (!objetivo.getUsuario().getId().equals(usuario.getId())) {
            throw new IllegalArgumentException("Você não tem permissão para excluir este objetivo.");
        }

        objetivoRepository.delete(objetivo);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public ObjetivoRespostaDTO buscar(Long id, String email) {
        return new ObjetivoRespostaDTO(objetivoRepository.findByIdAndUsuarioEmail(id, email)
                .orElseThrow(() -> new IllegalArgumentException("Mapa não encontrado.")));
    }

    @org.springframework.transaction.annotation.Transactional
    public ObjetivoRespostaDTO atualizar(Long id, ObjetivoCadastroDTO dto, String email) {
        Objetivo objetivo = objetivoRepository.findByIdAndUsuarioEmail(id, email)
                .orElseThrow(() -> new IllegalArgumentException("Mapa não encontrado."));
        objetivo.setTitulo(dto.getTitulo());
        objetivo.setDescricao(dto.getDescricao());
        objetivo.setPrazo(dto.getPrazo());
        if (dto.getPrioridade() != null && !dto.getPrioridade().isBlank()) {
            objetivo.setPrioridade(PrioridadeObjetivo.valueOf(dto.getPrioridade().toUpperCase()));
        }
        return new ObjetivoRespostaDTO(objetivoRepository.save(objetivo));
    }

}
