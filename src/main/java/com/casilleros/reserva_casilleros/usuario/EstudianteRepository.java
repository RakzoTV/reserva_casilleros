package com.casilleros.reserva_casilleros.usuario;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.usuario.entities.EstudianteEntity;

@Repository
public interface EstudianteRepository extends JpaRepository<EstudianteEntity, Long> {

    @Override
    @EntityGraph(attributePaths = "usuario")
    List<EstudianteEntity> findAll();

    Optional<EstudianteEntity> findByUsuario_IdUsuario(Long idUsuario);

    boolean existsByRegistro(String registro);
}
