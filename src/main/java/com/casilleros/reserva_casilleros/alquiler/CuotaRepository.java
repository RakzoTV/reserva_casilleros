package com.casilleros.reserva_casilleros.alquiler;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;

@Repository
public interface CuotaRepository extends JpaRepository<CuotaEntity, Long> {

    List<CuotaEntity> findByAlquilerOrderByPeriodoAscIdCuotaAsc(AlquilerEntity alquiler);
}
