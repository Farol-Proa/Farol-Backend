package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByEtapa_IdAndEtapa_Objetivo_Usuario_EmailOrderByIdAsc(Long etapaId, String email);
    Optional<Quiz> findByIdAndEtapa_Objetivo_Usuario_Email(Long id, String email);
}
