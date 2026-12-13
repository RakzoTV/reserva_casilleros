package com.casilleros.reserva_casilleros.usuario;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.usuario.entities.RolEntity;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;

@Repository
public interface RolRepository extends JpaRepository<RolEntity, Long> {

    Optional<RolEntity> findByNombre(NombreRol nombre);
}
