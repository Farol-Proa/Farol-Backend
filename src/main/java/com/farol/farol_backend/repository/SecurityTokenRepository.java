package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.SecurityToken;
import com.farol.farol_backend.model.SecurityTokenTipo;
import java.time.LocalDateTime;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SecurityTokenRepository extends JpaRepository<SecurityToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SecurityToken> findFirstByTokenHashAndTipoAndUsadoEmIsNullAndExpiraEmAfter(
            String tokenHash, SecurityTokenTipo tipo, LocalDateTime agora);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SecurityToken> findFirstByUsuarioIdAndTipoAndUsadoEmIsNullAndExpiraEmAfter(
            Long usuarioId, SecurityTokenTipo tipo, LocalDateTime agora);

    Optional<SecurityToken> findFirstByUsuarioIdAndTipoOrderByCriadoEmDesc(
            Long usuarioId, SecurityTokenTipo tipo);

    long countByUsuario_IdAndCriadoEmAfter(Long usuarioId, LocalDateTime desde);

    long countByUsuario_IdAndTipoAndCriadoEmAfter(Long usuarioId, SecurityTokenTipo tipo, LocalDateTime desde);

    @Modifying
    @Query("update SecurityToken t set t.usadoEm = :agora " +
            "where t.usuario.id = :usuarioId and t.tipo = :tipo and t.usadoEm is null")
    int invalidarAtivos(@Param("usuarioId") Long usuarioId,
                        @Param("tipo") SecurityTokenTipo tipo,
                        @Param("agora") LocalDateTime agora);

    @Modifying
    @Query("update SecurityToken t set t.usadoEm = :agora " +
            "where t.usuario.id = :usuarioId and t.usadoEm is null")
    int invalidarTodosAtivos(@Param("usuarioId") Long usuarioId,
                             @Param("agora") LocalDateTime agora);
}
