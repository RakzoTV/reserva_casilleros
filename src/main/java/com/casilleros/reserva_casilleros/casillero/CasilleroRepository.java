package com.casilleros.reserva_casilleros.casillero;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.estante.entities.EstanteEntity;
import com.casilleros.reserva_casilleros.usuario.entities.EstudianteEntity;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;
import jakarta.persistence.LockModeType;

@Repository
public interface CasilleroRepository extends JpaRepository<CasilleroEntity, Long> {

    @EntityGraph(attributePaths = "zona")
    List<CasilleroEntity> findAllByOrderByNumeroAsc();

    @Query("select coalesce(max(c.numero), 0) from CasilleroEntity c")
    int ultimoNumero();

    List<CasilleroEntity> findByEstante(EstanteEntity estante);

    List<CasilleroEntity> findByEstanteIsNullAndZonaOrderByNumeroAsc(ZonaEntity zona);

    /** SELECT ... FOR UPDATE: otra operacion sobre el mismo casillero espera a que termine esta. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CasilleroEntity c where c.idCasillero = :id")
    Optional<CasilleroEntity> findParaActualizar(@Param("id") Long id);

    /** Bloquea en una sola operacion (RNF-03). Devuelve 1 si lo obtuvo y 0 si no estaba disponible. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CasilleroEntity c
            set c.estado = com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero.BLOQUEADO,
                c.bloqueadoPor = :estudiante,
                c.bloqueadoHasta = :hasta
            where c.idCasillero = :id
              and (c.estado = com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero.LIBRE
                   or (c.estado = com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero.BLOQUEADO
                       and c.bloqueadoHasta < :ahora))
            """)
    int bloquear(@Param("id") Long id, @Param("estudiante") EstudianteEntity estudiante,
                 @Param("hasta") LocalDateTime hasta, @Param("ahora") LocalDateTime ahora);

    /** Suelta los demas casilleros que el estudiante tenga bloqueados. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update CasilleroEntity c
            set c.estado = com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero.LIBRE,
                c.bloqueadoPor = null,
                c.bloqueadoHasta = null
            where c.bloqueadoPor = :estudiante
              and c.estado = com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero.BLOQUEADO
              and c.idCasillero <> :idElegido
            """)
    int soltarOtrosBloqueos(@Param("estudiante") EstudianteEntity estudiante, @Param("idElegido") Long idElegido);
}
