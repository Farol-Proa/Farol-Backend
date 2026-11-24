package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.PerfilMentor;
import com.farol.farol_backend.model.SolicitacaoMentoria;
import com.farol.farol_backend.model.StatusSolicitacaoMentoria;
import com.farol.farol_backend.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SolicitacaoMentoriaRepository extends JpaRepository<SolicitacaoMentoria, Long> {
    List<SolicitacaoMentoria> findByMentorUsuarioEmailAndStatus(String email, StatusSolicitacaoMentoria status);
    List<SolicitacaoMentoria> findByMentorUsuarioEmailOrderByCriadoEmDesc(String email);
    List<SolicitacaoMentoria> findByMentoradoEmailOrderByCriadoEmDesc(String email);
    Optional<SolicitacaoMentoria> findFirstByMentoradoIdAndStatusOrderByCriadoEmDesc(Long mentoradoId, StatusSolicitacaoMentoria status);
    boolean existsByMentoradoIdAndMentorIdAndStatus(Long mentoradoId, Long mentorId, StatusSolicitacaoMentoria status);
    boolean existsByMentoradoIdAndStatus(Long mentoradoId, StatusSolicitacaoMentoria status);
}
