package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.PerfilMentor;
import com.farol.farol_backend.model.StatusMentor;
import com.farol.farol_backend.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PerfilMentorRepository extends JpaRepository<PerfilMentor, Long> {
    Optional<PerfilMentor> findByUsuario(Usuario usuario);
    Optional<PerfilMentor> findByUsuarioEmail(String email);
    Optional<PerfilMentor> findByUsuarioId(Long usuarioId);
    List<PerfilMentor> findByStatus(StatusMentor status);
    boolean existsByUsuario(Usuario usuario);
}
