package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.StatusVinculoMentoria;
import com.farol.farol_backend.model.VinculoMentoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VinculoMentoriaRepository extends JpaRepository<VinculoMentoria, Long> {
    Optional<VinculoMentoria> findByMentoradoEmailAndStatus(String email, StatusVinculoMentoria status);
    Optional<VinculoMentoria> findByMentoradoIdAndStatus(Long mentoradoId, StatusVinculoMentoria status);
    boolean existsByMentoradoIdAndStatus(Long mentoradoId, StatusVinculoMentoria status);
    List<VinculoMentoria> findByMentorUsuarioEmailOrderByIniciadoEmDesc(String email);
    List<VinculoMentoria> findByMentorUsuarioEmailAndStatusOrderByIniciadoEmDesc(String email, StatusVinculoMentoria status);
}
