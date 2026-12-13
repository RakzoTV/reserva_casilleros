package com.casilleros.reserva_casilleros.alquiler;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.alquiler.Deuda.CuotaPendiente;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import com.casilleros.reserva_casilleros.configuracioncobro.ConfiguracionCobroService;
import com.casilleros.reserva_casilleros.pago.DetallePagoRepository;
import com.casilleros.reserva_casilleros.pago.entities.DetallePagoEntity;
import com.casilleros.reserva_casilleros.pago.entities.PagoEntity;
import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeudaService {

    private final CuotaRepository cuotaRepository;
    private final DetallePagoRepository detallePagoRepository;
    private final ConfiguracionCobroService configuracionCobroService;

    /**
     * CU-07: suma (monto + mora) de cada cuota menos lo pagado y confirmado.
     * La deuda no se guarda. Las reservas y los alquileres cancelados no generan deuda.
     */
    @Transactional(readOnly = true)
    public Deuda calcular(AlquilerEntity alquiler, LocalDateTime ahora) {
        List<CuotaPendiente> pendientes = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        if (alquiler.getEstado() != EstadoAlquiler.ACTIVO && alquiler.getEstado() != EstadoAlquiler.FINALIZADO) {
            return new Deuda(pendientes, total);
        }
        BigDecimal montoMora = configuracionCobroService.vigente().getMontoMora();
        List<DetallePagoEntity> detalles = detallePagoRepository.findByAlquiler(alquiler);
        for (CuotaEntity cuota : cuotaRepository.findByAlquilerOrderByPeriodoAscIdCuotaAsc(alquiler)) {
            BigDecimal mora = moraDe(cuota, detalles, montoMora, ahora);
            BigDecimal pagado = pagadoDe(cuota, detalles);
            BigDecimal saldo = cuota.getMonto().add(mora).subtract(pagado);
            if (saldo.signum() > 0) {
                pendientes.add(new CuotaPendiente(cuota, mora, pagado, saldo));
                total = total.add(saldo);
            }
        }
        return new Deuda(pendientes, total);
    }

    /** Guarda en cada cuota la mora que le corresponde a esta fecha. Repetirlo no cambia nada. */
    @Transactional
    public void aplicarMora(AlquilerEntity alquiler, LocalDateTime ahora) {
        BigDecimal montoMora = configuracionCobroService.vigente().getMontoMora();
        List<DetallePagoEntity> detalles = detallePagoRepository.findByAlquiler(alquiler);
        for (CuotaEntity cuota : cuotaRepository.findByAlquilerOrderByPeriodoAscIdCuotaAsc(alquiler)) {
            cuota.setMora(moraDe(cuota, detalles, montoMora, ahora));
        }
    }

    /** RN-10: recargo fijo, una sola vez por cuota, desde el dia siguiente al plazo. */
    private BigDecimal moraDe(CuotaEntity cuota, List<DetallePagoEntity> detalles, BigDecimal montoMora,
            LocalDateTime ahora) {
        if (cuota.getMora().signum() > 0) {
            return cuota.getMora();
        }
        if (cuota.getTipo() != TipoCuota.MENSUALIDAD || !ahora.toLocalDate().isAfter(cuota.getFechaVencimiento())) {
            return BigDecimal.ZERO;
        }
        BigDecimal cubierto = BigDecimal.ZERO;
        for (DetallePagoEntity detalle : detalles) {
            if (esDe(cuota, detalle) && evitaMora(detalle.getPago(), cuota, ahora)) {
                cubierto = cubierto.add(detalle.getMontoAplicado());
            }
        }
        return cubierto.compareTo(cuota.getMonto()) >= 0 ? BigDecimal.ZERO : montoMora;
    }

    /** RN-17: un pago fisico pendiente cuenta si se genero dentro del plazo y aun no vencio. */
    private boolean evitaMora(PagoEntity pago, CuotaEntity cuota, LocalDateTime ahora) {
        if (pago.getEstado() == EstadoPago.CONFIRMADO) {
            return true;
        }
        return pago.getEstado() == EstadoPago.PENDIENTE
                && !pago.vencido(ahora)
                && !pago.getFecha().toLocalDate().isAfter(cuota.getFechaVencimiento());
    }

    private BigDecimal pagadoDe(CuotaEntity cuota, List<DetallePagoEntity> detalles) {
        return detalles.stream()
                .filter(d -> esDe(cuota, d) && d.getPago().getEstado() == EstadoPago.CONFIRMADO)
                .map(DetallePagoEntity::getMontoAplicado)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private boolean esDe(CuotaEntity cuota, DetallePagoEntity detalle) {
        return detalle.getCuota().getIdCuota().equals(cuota.getIdCuota());
    }
}
