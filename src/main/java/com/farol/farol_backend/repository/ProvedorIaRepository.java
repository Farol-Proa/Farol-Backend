package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.ProvedorIa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProvedorIaRepository extends JpaRepository<ProvedorIa, Long> {
    Optional<ProvedorIa> findByNomeIgnoreCase(String nome);
}
