package com.casilleros.reserva_casilleros.estante;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.estante.entities.EstanteEntity;

@Repository
public interface EstanteRepository extends JpaRepository<EstanteEntity, Long> {

    @EntityGraph(attributePaths = "zona")
    List<EstanteEntity> findAllByOrderByCodigoAsc();
}
