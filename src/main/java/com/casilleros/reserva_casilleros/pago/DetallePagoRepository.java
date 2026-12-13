package com.casilleros.reserva_casilleros.pago;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.pago.entities.DetallePagoEntity;

@Repository
public interface DetallePagoRepository extends JpaRepository<DetallePagoEntity, Long> {

    @Query("select d from DetallePagoEntity d join fetch d.pago where d.cuota.alquiler = :alquiler")
    List<DetallePagoEntity> findByAlquiler(@Param("alquiler") AlquilerEntity alquiler);
}
