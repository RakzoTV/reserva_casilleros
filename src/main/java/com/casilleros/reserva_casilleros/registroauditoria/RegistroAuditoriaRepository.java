package com.casilleros.reserva_casilleros.registroauditoria;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.registroauditoria.entities.RegistroAuditoriaEntity;

@Repository
public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoriaEntity, Long> {

    @EntityGraph(attributePaths = "usuario")
    List<RegistroAuditoriaEntity> findAllByOrderByIdRegistroAuditoriaDesc();
}
