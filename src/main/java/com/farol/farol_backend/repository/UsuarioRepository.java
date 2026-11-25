package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Usuario;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.id = :id")
    Optional<Usuario> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE LOWER(TRIM(u.email)) = LOWER(TRIM(:email))")
    Optional<Usuario> findByEmailForUpdate(@Param("email") String email);

    @Query(value = "SELECT COUNT(*) FROM assinaturas a " +
                   "JOIN planos p ON p.id = a.plano_id " +
                   "WHERE a.usuario_id = :usuarioId " +
                   "AND a.status = 'ATIVA' " +
                   "AND a.inicio_em <= CURRENT_TIMESTAMP " +
                   "AND (a.fim_em IS NULL OR a.fim_em > CURRENT_TIMESTAMP) " +
                   "AND p.ativo = 1 " +
                   "AND UPPER(TRIM(p.nome)) IN ('PREMIUM', 'PREMIUM MENSAL', 'PREMIUM ANUAL')",
           nativeQuery = true)
    long countAssinaturasPremiumAtivas(@Param("usuarioId") Long usuarioId);
}
