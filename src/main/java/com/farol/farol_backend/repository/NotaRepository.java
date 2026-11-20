package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Nota;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotaRepository extends JpaRepository<Nota, Long> {
    List<Nota> findAllByUsuarioEmailOrderByIdAsc(String email);
    Optional<Nota> findByIdAndUsuarioEmail(Long id, String email);
}