package com.casilleros.reserva_casilleros.casillero.entities;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.estante.entities.EstanteEntity;
import com.casilleros.reserva_casilleros.usuario.entities.EstudianteEntity;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "casillero")
public class CasilleroEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCasillero;

    @Column(nullable = false, unique = true)
    private Integer numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_zona", nullable = false)
    private ZonaEntity zona;

    // Lugar en el plano. Su zona es siempre la del estante
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_estante")
    private EstanteEntity estante;

    private Integer fila;

    private Integer columna;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoCasillero estado = EstadoCasillero.LIBRE;

    private LocalDateTime bloqueadoHasta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bloqueado_por")
    private EstudianteEntity bloqueadoPor;

    // Solo mientras esta INHABILITADO
    private String motivoInhabilitado;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    private LocalDateTime actualizadoEn;

    public boolean bloqueadoVigentePara(EstudianteEntity estudiante, LocalDateTime ahora) {
        return estadoVigente(ahora) == EstadoCasillero.BLOQUEADO
                && bloqueadoPor != null
                && bloqueadoPor.getIdEstudiante().equals(estudiante.getIdEstudiante());
    }

    /** Cambia a un estado sin bloqueo temporal. */
    public void asignar(EstadoCasillero nuevoEstado) {
        estado = nuevoEstado;
        bloqueadoPor = null;
        bloqueadoHasta = null;
        motivoInhabilitado = null;
    }

    public void inhabilitar(String motivo) {
        asignar(EstadoCasillero.INHABILITADO);
        motivoInhabilitado = motivo;
    }

    /** Un bloqueo vencido cuenta como LIBRE aunque la fila aun diga BLOQUEADO. */
    public EstadoCasillero estadoVigente(LocalDateTime ahora) {
        boolean bloqueoVencido = estado == EstadoCasillero.BLOQUEADO
                && (bloqueadoHasta == null || bloqueadoHasta.isBefore(ahora));
        return bloqueoVencido ? EstadoCasillero.LIBRE : estado;
    }
}
