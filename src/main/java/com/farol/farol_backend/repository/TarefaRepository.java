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

    @org.springframework.data.jpa.repository.Query("SELECT t FROM Tarefa t WHERE t.etapa.objetivo.usuario.email = :email AND t.status = 'CONCLUIDA' AND t.concluidaEm IS NOT NULL ORDER BY t.concluidaEm ASC")
    List<Tarefa> findTarefasConcluidasPorUsuarioEmail(@org.springframework.data.repository.query.Param("email") String email);
}