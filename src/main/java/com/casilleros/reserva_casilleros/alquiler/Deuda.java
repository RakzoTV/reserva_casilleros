package com.casilleros.reserva_casilleros.alquiler;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;

/** Resultado del calculo de deuda: cuotas con saldo, de la mas antigua a la mas reciente, y el total. */
public record Deuda(List<CuotaPendiente> cuotas, BigDecimal total) {

    public record CuotaPendiente(CuotaEntity cuota, BigDecimal mora, BigDecimal pagado, BigDecimal saldo) {
    }

    public boolean sinSaldo() {
        return total.signum() == 0;
    }

    /** Mensualidades con saldo cuyo plazo sin mora ya paso. */
    public long mensualidadesVencidas(LocalDate hoy) {
        return cuotas.stream()
                .map(CuotaPendiente::cuota)
                .filter(c -> c.getTipo() == TipoCuota.MENSUALIDAD && hoy.isAfter(c.getFechaVencimiento()))
                .count();
    }
}
