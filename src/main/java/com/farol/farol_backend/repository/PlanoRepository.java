package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Plano;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PlanoRepository extends JpaRepository<Plano, Long> {

    Optional<Plano> findByNomeIgnoreCase(String nome);

    Optional<Plano> findByNomeIgnoreCaseAndAtivoTrue(String nome);

    @Query(value = "SELECT p.* FROM planos p " +
                   "JOIN assinaturas a ON a.plano_id = p.id " +
                   "WHERE a.usuario_id = :usuarioId " +
                   "AND a.status = 'ATIVA' " +
                   "AND a.inicio_em <= CURRENT_TIMESTAMP " +
                   "AND (a.fim_em IS NULL OR a.fim_em > CURRENT_TIMESTAMP) " +
                   "AND p.ativo = 1 " +
                   "AND UPPER(TRIM(p.nome)) IN ('PREMIUM', 'PREMIUM MENSAL', 'PREMIUM ANUAL') " +
                   "ORDER BY a.inicio_em DESC, a.id DESC LIMIT 1",
           nativeQuery = true)
    Optional<Plano> findPlanoPremiumAtivoPorUsuarioId(@Param("usuarioId") Long usuarioId);
}
