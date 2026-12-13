package com.casilleros.reserva_casilleros.configuracioncobro;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.configuracioncobro.entities.ConfiguracionCobroEntity;

@Repository
public interface ConfiguracionCobroRepository extends JpaRepository<ConfiguracionCobroEntity, Long> {

    Optional<ConfiguracionCobroEntity> findFirstByOrderByIdConfiguracionCobroAsc();
}
