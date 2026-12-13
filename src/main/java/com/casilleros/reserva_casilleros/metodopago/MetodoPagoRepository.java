package com.casilleros.reserva_casilleros.metodopago;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;

@Repository
public interface MetodoPagoRepository extends JpaRepository<MetodoPagoEntity, Long> {

    List<MetodoPagoEntity> findAllByOrderByIdMetodoPagoAsc();

    boolean existsByNombre(String nombre);
}
