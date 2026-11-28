package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.ReuniaoMentoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReuniaoMentoriaRepository extends JpaRepository<ReuniaoMentoria, Long> {

    List<ReuniaoMentoria> findByVinculoIdOrderByDataHoraAsc(Long vinculoId);

    List<ReuniaoMentoria> findByVinculoMentorUsuarioEmailOrderByDataHoraAsc(String email);

    List<ReuniaoMentoria> findByVinculoMentoradoEmailOrderByDataHoraAsc(String email);
}
