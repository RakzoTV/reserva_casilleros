package com.casilleros.reserva_casilleros.alquiler;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.usuario.entities.EstudianteEntity;
import jakarta.persistence.LockModeType;

@Repository
public interface AlquilerRepository extends JpaRepository<AlquilerEntity, Long> {

    @EntityGraph(attributePaths = {"casillero.zona", "casillero.estante", "estudiante.usuario"})
    List<AlquilerEntity> findAllByOrderByIdAlquilerDesc();

    boolean existsByEstudianteAndEstadoIn(EstudianteEntity estudiante, Collection<EstadoAlquiler> estados);

    Optional<AlquilerEntity> findByEstudianteAndEstadoIn(EstudianteEntity estudiante, Collection<EstadoAlquiler> estados);

    List<AlquilerEntity> findByEstudianteAndEstado(EstudianteEntity estudiante, EstadoAlquiler estado);

    /** Alquileres que revisan las tareas automaticas. */
    @Query("""
            select a.idAlquiler from AlquilerEntity a
            where a.estado <> com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler.CANCELADO
            order by a.idAlquiler
            """)
    List<Long> findIdsNoCancelados();

    /** SELECT ... FOR UPDATE: los cambios en los pagos de un alquiler se hacen de a uno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AlquilerEntity a where a.idAlquiler = :id")
    Optional<AlquilerEntity> findParaActualizar(@Param("id") Long id);
}
