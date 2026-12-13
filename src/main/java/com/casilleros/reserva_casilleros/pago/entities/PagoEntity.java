package com.casilleros.reserva_casilleros.pago.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import com.casilleros.reserva_casilleros.common.DiasHabiles;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;
import com.casilleros.reserva_casilleros.usuario.entities.UsuarioEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "pago")
public class PagoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idPago;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_alquiler", nullable = false)
    private AlquilerEntity alquiler;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_metodo_pago", nullable = false)
    private MetodoPagoEntity metodoPago;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPago estado;

    // Fecha en que se genero el pago; la de confirmacion queda en la auditoria
    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(nullable = false, unique = true, updatable = false)
    private UUID claveIdempotencia;

    // Admin que recibio el dinero (solo pagos fisicos)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "confirmado_por")
    private UsuarioEntity confirmadoPor;

    @OneToMany(mappedBy = "pago", cascade = CascadeType.ALL)
    @Builder.Default
    private List<DetallePagoEntity> detalles = new ArrayList<>();

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    private LocalDateTime actualizadoEn;

    /** Limite para pagar en caja; null si el pago no esta pendiente. */
    public LocalDateTime limitePendiente() {
        return estado == EstadoPago.PENDIENTE ? DiasHabiles.vencimientoPagoFisico(fecha.toLocalDate()) : null;
    }

    /** RN-07 y RN-16: un pago pendiente vence al final del segundo dia habil. */
    public boolean vencido(LocalDateTime ahora) {
        return estado == EstadoPago.PENDIENTE && ahora.isAfter(limitePendiente());
    }

    /** El pago inicial es el unico que incluye el candado. */
    public boolean esInicial() {
        return detalles.stream().anyMatch(d -> d.getCuota().getTipo() == TipoCuota.CANDADO);
    }
}
