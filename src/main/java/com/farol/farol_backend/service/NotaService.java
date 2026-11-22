package com.farol.farol_backend.service;

import com.farol.farol_backend.dto.NotaAtualizacaoDTO;
import com.farol.farol_backend.dto.NotaRequestDTO;
import com.farol.farol_backend.dto.NotaResponseDTO;
import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Nota;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.NotaRepository;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.repository.UsuarioRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@Service
public class NotaService {
    private final NotaRepository notas;
    private final UsuarioRepository usuarios;
    private final ObjetivoRepository objetivos;
    private final EtapaRepository etapas;

    public NotaService(NotaRepository notas, UsuarioRepository usuarios,
                       ObjetivoRepository objetivos, EtapaRepository etapas) {
        this.notas = notas;
        this.usuarios = usuarios;
        this.objetivos = objetivos;
        this.etapas = etapas;
    }

    @Transactional(readOnly = true)
    public List<NotaResponseDTO> listar(String email, Long objetivoId, Long etapaId) {
        validarFiltros(email, objetivoId, etapaId);
        List<Nota> resultado;
        if (objetivoId != null && etapaId != null) resultado = notas.listarPorMapaEIlha(email, objetivoId, etapaId);
        else if (objetivoId != null) resultado = notas.listarPorMapa(email, objetivoId);
        else if (etapaId != null) resultado = notas.listarPorIlha(email, etapaId);
        else resultado = notas.findByUsuarioEmailOrderByAtualizadoEmDesc(email);
        return resultado.stream().map(NotaResponseDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public NotaResponseDTO buscar(Long id, String email) { return new NotaResponseDTO(nota(id, email)); }

    @Transactional
    public NotaResponseDTO criar(NotaRequestDTO dto, String email) {
        validarConteudo(dto.conteudo());
        Vinculo vinculo = vinculo(email, dto.objetivoId(), dto.etapaId());
        Usuario usuario = usuarios.findByEmail(email).orElseThrow(() -> naoEncontrado("Usuário não encontrado."));
        Nota nota = new Nota();
        nota.setUsuario(usuario);
        preencher(nota, dto.titulo(), dto.conteudo(), vinculo);
        return new NotaResponseDTO(notas.save(nota));
    }

    @Transactional
    public NotaResponseDTO atualizar(Long id, NotaAtualizacaoDTO dto, String email) {
        validarConteudo(dto.conteudo());
        Nota nota = nota(id, email);
        if (!nota.getRevisao().equals(dto.revisao()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A nota foi atualizada por outra gravação.");
        preencher(nota, dto.titulo(), dto.conteudo(), vinculo(email, dto.objetivoId(), dto.etapaId()));
        try {
            return new NotaResponseDTO(notas.saveAndFlush(nota));
        } catch (ObjectOptimisticLockingFailureException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A nota foi atualizada por outra gravação.");
        }
    }

    @Transactional
    public void excluir(Long id, String email) { notas.delete(nota(id, email)); }

    private Nota nota(Long id, String email) {
        return notas.findByIdAndUsuarioEmail(id, email).orElseThrow(() -> naoEncontrado("Nota não encontrada."));
    }

    private void validarFiltros(String email, Long objetivoId, Long etapaId) {
        if (objetivoId != null && objetivos.findByIdAndUsuarioEmail(objetivoId, email).isEmpty())
            throw naoEncontrado("Mapa não encontrado.");
        if (etapaId != null) {
            Etapa etapa = etapas.findByIdAndObjetivoUsuarioEmail(etapaId, email)
                    .orElseThrow(() -> naoEncontrado("Ilha não encontrada."));
            if (objetivoId != null && !etapa.getObjetivo().getId().equals(objetivoId))
                throw naoEncontrado("Ilha não encontrada neste mapa.");
        }
    }

    private Vinculo vinculo(String email, Long objetivoId, Long etapaId) {
        if (objetivoId != null && etapaId != null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Uma nota pode ter apenas uma associação.");
        Objetivo objetivo = null;
        Etapa etapa = null;
        if (objetivoId != null) objetivo = objetivos.findByIdAndUsuarioEmail(objetivoId, email)
                .orElseThrow(() -> naoEncontrado("Mapa não encontrado."));
        if (etapaId != null) etapa = etapas.findByIdAndObjetivoUsuarioEmail(etapaId, email)
                .orElseThrow(() -> naoEncontrado("Ilha não encontrada."));
        return new Vinculo(objetivo, etapa);
    }

    private void preencher(Nota nota, String titulo, JsonNode conteudo, Vinculo vinculo) {
        nota.setTitulo(titulo.trim());
        nota.setConteudo(conteudo.deepCopy());
        nota.setObjetivo(vinculo.objetivo());
        nota.setEtapa(vinculo.etapa());
    }

    private void validarConteudo(JsonNode conteudo) {
        // BlockNote's native document is an array of blocks; [] is its valid empty document.
        if (conteudo == null || !conteudo.isArray() || conteudo.size() > 10_000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Conteúdo deve ser um documento JSON em lista.");
        for (JsonNode bloco : conteudo) {
            if (!bloco.isObject() || !bloco.path("type").isTextual())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cada bloco do documento deve ter um tipo textual.");
        }
    }

    private ResponseStatusException naoEncontrado(String mensagem) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, mensagem);
    }
    private record Vinculo(Objetivo objetivo, Etapa etapa) {}
}
