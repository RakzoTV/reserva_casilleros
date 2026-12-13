package com.casilleros.reserva_casilleros.pago;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.pago.entities.CodigoVerificacionEntity;
import com.casilleros.reserva_casilleros.pago.entities.PagoEntity;
import com.casilleros.reserva_casilleros.pago.enums.TipoCodigo;

@Repository
public interface CodigoVerificacionRepository extends JpaRepository<CodigoVerificacionEntity, Long> {

    List<CodigoVerificacionEntity> findByPagoOrderByIdCodigoVerificacionAsc(PagoEntity pago);

    List<CodigoVerificacionEntity> findByPagoInOrderByIdCodigoVerificacionAsc(Collection<PagoEntity> pagos);

    Optional<CodigoVerificacionEntity> findByPagoAndTipo(PagoEntity pago, TipoCodigo tipo);

    Optional<CodigoVerificacionEntity> findByValor(String valor);

    @Query("select c.pago.alquiler.idAlquiler from CodigoVerificacionEntity c where c.valor = :valor")
    Optional<Long> findIdAlquiler(@Param("valor") String valor);

    boolean existsByValor(String valor);
}
