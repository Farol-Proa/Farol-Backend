package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.MensagemMentoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MensagemMentoriaRepository extends JpaRepository<MensagemMentoria, Long> {

    List<MensagemMentoria> findByVinculoIdOrderByCriadoEmAsc(Long vinculoId);

    @Modifying
    @Query("UPDATE MensagemMentoria m SET m.lida = true WHERE m.vinculo.id = :vinculoId AND m.destinatario.id = :destinatarioId AND m.lida = false")
    void marcarMensagensRecebidasComoLidas(@Param("vinculoId") Long vinculoId, @Param("destinatarioId") Long destinatarioId);

    long countByVinculoIdAndDestinatarioIdAndLidaFalse(Long vinculoId, Long destinatarioId);
}
