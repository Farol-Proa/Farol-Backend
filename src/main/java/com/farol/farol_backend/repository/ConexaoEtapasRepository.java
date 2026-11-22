package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.ConexaoEtapas;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConexaoEtapasRepository extends JpaRepository<ConexaoEtapas, Long> {
    List<ConexaoEtapas> findByObjetivoId(Long objetivoId);
    Optional<ConexaoEtapas> findByIdAndObjetivoUsuarioEmail(Long id, String email);
    boolean existsByObjetivoIdAndOrigemIdAndDestinoId(Long objetivoId, Long origemId, Long destinoId);
}
