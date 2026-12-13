package com.casilleros.reserva_casilleros.estante.entities;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;
import jakarta.persistence.*;
import lombok.*;

/** Mueble del plano, de tamano fijo, con sus casilleros en filas y columnas. Todo el estante pertenece a una zona. */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "estante")
public class EstanteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idEstante;

    // Letra que lo identifica en el plano
    @Column(nullable = false, unique = true, length = 5)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_zona", nullable = false)
    private ZonaEntity zona;

    @Column(nullable = false)
    private Integer filas;

    @Column(nullable = false)
    private Integer columnas;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    private LocalDateTime actualizadoEn;
}
