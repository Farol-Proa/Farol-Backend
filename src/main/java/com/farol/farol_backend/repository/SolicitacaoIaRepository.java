package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.SolicitacaoIa;
import com.farol.farol_backend.model.StatusSolicitacaoIa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;

@Repository
public interface SolicitacaoIaRepository extends JpaRepository<SolicitacaoIa, Long> {

    @Query("SELECT COUNT(s) FROM SolicitacaoIa s WHERE s.usuario.id = :usuarioId AND s.status IN :statuses AND s.solicitadaEm >= :inicio AND s.solicitadaEm < :fim")
    long countSolicitacoesNoPeriodo(
            @Param("usuarioId") Long usuarioId,
            @Param("statuses") Collection<StatusSolicitacaoIa> statuses,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim
    );

    @Query("SELECT COALESCE(SUM(s.tokensEntrada + s.tokensSaida), 0) FROM SolicitacaoIa s WHERE s.usuario.id = :usuarioId AND s.status IN :statuses AND s.solicitadaEm >= :inicio AND s.solicitadaEm < :fim")
    long sumTokensNoPeriodo(
            @Param("usuarioId") Long usuarioId,
            @Param("statuses") Collection<StatusSolicitacaoIa> statuses,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim
    );
}
