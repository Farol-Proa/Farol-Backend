package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Topico;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicoRepository extends JpaRepository<Topico, Long> {
    List<Topico> findByEtapaIdOrderByOrdemAsc(Long etapaId);
    Optional<Topico> findByIdAndEtapaIdAndEtapaObjetivoUsuarioEmail(Long id, Long etapaId, String email);
}
