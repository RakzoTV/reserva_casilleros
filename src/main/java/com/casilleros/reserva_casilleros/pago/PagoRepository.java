package com.casilleros.reserva_casilleros.pago;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.pago.entities.PagoEntity;
import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;

@Repository
public interface PagoRepository extends JpaRepository<PagoEntity, Long> {

    Optional<PagoEntity> findByClaveIdempotencia(UUID claveIdempotencia);

    /** El pago inicial es siempre el primero del alquiler. */
    Optional<PagoEntity> findFirstByAlquilerOrderByIdPagoAsc(AlquilerEntity alquiler);

    Optional<PagoEntity> findByAlquilerAndEstado(AlquilerEntity alquiler, EstadoPago estado);

    List<PagoEntity> findByAlquilerAndEstadoNot(AlquilerEntity alquiler, EstadoPago estado);

    /** Solo el id: el pago se lee despues de bloquear el alquiler, para no usar datos viejos. */
    @Query("select p.alquiler.idAlquiler from PagoEntity p where p.idPago = :idPago")
    Optional<Long> findIdAlquiler(@Param("idPago") Long idPago);

    @EntityGraph(attributePaths = {"metodoPago", "alquiler.casillero", "alquiler.estudiante.usuario"})
    List<PagoEntity> findAllByOrderByIdPagoDesc();

    @EntityGraph(attributePaths = {"metodoPago", "alquiler.casillero", "alquiler.estudiante.usuario"})
    List<PagoEntity> findByAlquiler_Estudiante_IdEstudianteOrderByIdPagoDesc(Long idEstudiante);
}
