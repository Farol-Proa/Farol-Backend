package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.TokenAprovacaoMentor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TokenAprovacaoMentorRepository extends JpaRepository<TokenAprovacaoMentor, Long> {

    Optional<TokenAprovacaoMentor> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TokenAprovacaoMentor t WHERE t.tokenHash = :tokenHash")
    Optional<TokenAprovacaoMentor> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    List<TokenAprovacaoMentor> findByMentorIdAndUsadoEmIsNull(Long mentorId);

    boolean existsByMentorId(Long mentorId);

    @Modifying
    @Query("UPDATE TokenAprovacaoMentor t SET t.usadoEm = :agora WHERE t.mentor.id = :mentorId AND t.usadoEm IS NULL")
    int invalidarAtivosDoMentor(@Param("mentorId") Long mentorId, @Param("agora") LocalDateTime agora);
}
