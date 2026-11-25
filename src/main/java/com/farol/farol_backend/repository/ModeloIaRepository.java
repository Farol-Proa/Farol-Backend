package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.ModeloIa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ModeloIaRepository extends JpaRepository<ModeloIa, Long> {
    Optional<ModeloIa> findByNomeModeloIgnoreCase(String nomeModelo);
    Optional<ModeloIa> findByProvedorNomeIgnoreCaseAndNomeModeloIgnoreCase(String nomeProvedor, String nomeModelo);
}
