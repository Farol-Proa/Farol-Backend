package com.farol.farol_backend.repository;

import com.farol.farol_backend.model.Nota;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotaRepository extends JpaRepository<Nota, Long> {
    List<Nota> findByUsuarioEmailOrderByAtualizadoEmDesc(String email);

    @Query("select n from Nota n left join n.objetivo o left join n.etapa e " +
            "where n.usuario.email = :email and (o.id = :objetivoId or e.objetivo.id = :objetivoId) " +
            "order by n.atualizadoEm desc")
    List<Nota> listarPorMapa(@Param("email") String email, @Param("objetivoId") Long objetivoId);

    @Query("select n from Nota n where n.usuario.email = :email and n.etapa.id = :etapaId " +
            "order by n.atualizadoEm desc")
    List<Nota> listarPorIlha(@Param("email") String email, @Param("etapaId") Long etapaId);

    @Query("select n from Nota n where n.usuario.email = :email and n.etapa.id = :etapaId " +
            "and n.etapa.objetivo.id = :objetivoId order by n.atualizadoEm desc")
    List<Nota> listarPorMapaEIlha(@Param("email") String email,
                                  @Param("objetivoId") Long objetivoId,
                                  @Param("etapaId") Long etapaId);

    Optional<Nota> findByIdAndUsuarioEmail(Long id, String email);
}
