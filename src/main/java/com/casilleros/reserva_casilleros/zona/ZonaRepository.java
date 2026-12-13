package com.casilleros.reserva_casilleros.zona;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;

@Repository
public interface ZonaRepository extends JpaRepository<ZonaEntity, Long> {

    List<ZonaEntity> findAllByOrderByIdZonaAsc();

    Optional<ZonaEntity> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);
}
