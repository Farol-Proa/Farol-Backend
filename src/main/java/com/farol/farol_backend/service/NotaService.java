package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.NotaCadastroDTO;
import com.farol.farol_backend.dto.NotaRespostaDTO;
import com.farol.farol_backend.model.Nota;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.NotaRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotaService {
    private final NotaRepository notaRepository;
    private final UsuarioRepository usuarioRepository;

    public NotaService(NotaRepository notaRepository, UsuarioRepository usuarioRepository) {
        this.notaRepository = notaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<NotaRespostaDTO> listar(String email) {
        return notaRepository.findAllByUsuarioEmailOrderByIdAsc(email)
                .stream().map(NotaRespostaDTO::new).toList();
    }

    @Transactional
    public NotaRespostaDTO criar(NotaCadastroDTO dto, String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
        Nota nota = new Nota();
        nota.setUsuario(usuario);
        nota.setTexto(dto.getTexto());
        nota.setConcluida(Boolean.TRUE.equals(dto.getConcluida()));
        return new NotaRespostaDTO(notaRepository.save(nota));
    }

    @Transactional
    public NotaRespostaDTO atualizar(Long id, NotaCadastroDTO dto, String email) {
        Nota nota = buscarDoUsuario(id, email);
        nota.setTexto(dto.getTexto());
        nota.setConcluida(Boolean.TRUE.equals(dto.getConcluida()));
        return new NotaRespostaDTO(notaRepository.save(nota));
    }

    @Transactional
    public void excluir(Long id, String email) {
        notaRepository.delete(buscarDoUsuario(id, email));
    }

    private Nota buscarDoUsuario(Long id, String email) {
        return notaRepository.findByIdAndUsuarioEmail(id, email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nota não encontrada."));
    }
}