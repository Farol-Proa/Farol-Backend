package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.model.StatusObjetivo;
import com.farol.farol_backend.model.Usuario;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ObjetivoRepository extends JpaRepository<Objetivo, Long> {

    List<Objetivo> findByUsuarioOrderByOrdemAsc(Usuario usuario);
    List<Objetivo> findByUsuarioEmailOrderByOrdemAsc(String email);

    long countByUsuarioEmail(String email);

    long countByUsuarioAndStatusNotIn(Usuario usuario, Collection<StatusObjetivo> statuses);

    long countByUsuarioEmailAndStatusNotIn(String email, Collection<StatusObjetivo> statuses);

    Optional<Objetivo> findByIdAndUsuarioEmail(Long id, String email);

}
