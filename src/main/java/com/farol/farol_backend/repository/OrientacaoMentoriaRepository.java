package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.OrientacaoMentoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrientacaoMentoriaRepository extends JpaRepository<OrientacaoMentoria, Long> {

    List<OrientacaoMentoria> findByVinculoIdOrderByCriadoEmDesc(Long vinculoId);

    List<OrientacaoMentoria> findByVinculoMentorUsuarioEmailOrderByCriadoEmDesc(String email);

    List<OrientacaoMentoria> findByVinculoMentoradoEmailOrderByCriadoEmDesc(String email);
}
