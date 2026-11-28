package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.TentativaQuiz;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TentativaQuizRepository extends JpaRepository<TentativaQuiz, Long> {
    List<TentativaQuiz> findByQuiz_IdAndUsuario_EmailOrderByEnviadoEmDesc(Long quizId, String email);
}
