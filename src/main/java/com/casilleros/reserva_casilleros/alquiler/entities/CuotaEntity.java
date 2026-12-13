package com.casilleros.reserva_casilleros.alquiler.entities;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "cuota",
    uniqueConstraints = @UniqueConstraint(name = "ux_cuota_alquiler_tipo_periodo",
        columnNames = {"id_alquiler", "tipo", "periodo"}))
public class CuotaEntity {

    /** RN-09: dias calendario para pagar sin mora. */
    public static final int DIAS_SIN_MORA = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCuota;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_alquiler", nullable = false)
    private AlquilerEntity alquiler;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoCuota tipo;

    // Fecha de emision de la cuota
    @Column(nullable = false)
    private LocalDate periodo;

    // periodo + 5 dias
    @Column(nullable = false)
    private LocalDate fechaVencimiento;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal mora = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    private LocalDateTime actualizadoEn;

    /** Fija la fecha de emision y, con ella, el plazo sin mora. */
    public void emitir(LocalDate fecha) {
        periodo = fecha;
        fechaVencimiento = fecha.plusDays(DIAS_SIN_MORA);
    }
}
