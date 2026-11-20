package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Tarefa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TarefaRepository extends JpaRepository<Tarefa, Long> {
    List<Tarefa> findByEtapa_IdOrderByOrdemAsc(Long etapaId);
    List<Tarefa> findByEtapa_IdInOrderByEtapa_IdAscOrdemAsc(List<Long> etapaIds);
    long countByEtapa_IdAndConcluidaTrue(Long etapaId);
    long countByEtapa_Id(Long etapaId);
}