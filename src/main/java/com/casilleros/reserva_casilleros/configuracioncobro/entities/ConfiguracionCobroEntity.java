package com.casilleros.reserva_casilleros.configuracioncobro.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "configuracion_cobro")
public class ConfiguracionCobroEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idConfiguracionCobro;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montoMora;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precioCandado;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    private LocalDateTime actualizadoEn;
}
