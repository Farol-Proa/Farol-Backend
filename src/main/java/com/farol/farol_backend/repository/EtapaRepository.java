package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Etapa;
import com.farol.farol_backend.model.Objetivo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EtapaRepository extends JpaRepository<Etapa, Long> {
    List<Etapa> findByObjetivoOrderByOrdemAsc(Objetivo objetivo);
    List<Etapa> findByObjetivo_IdInOrderByObjetivo_IdAscOrdemAsc(List<Long> objetivoIds);
    void deleteByObjetivoId(Long objetivoId);
    boolean existsByIdAndObjetivoUsuarioEmail(Long etapaId, String email);
    boolean existsByIdAndObjetivoId(Long etapaId, Long objetivoId);
    Optional<Etapa> findByIdAndObjetivoUsuarioEmail(Long etapaId, String email);
}
