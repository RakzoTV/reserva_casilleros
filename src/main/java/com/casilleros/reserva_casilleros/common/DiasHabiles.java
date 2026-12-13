package com.casilleros.reserva_casilleros.common;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Dias habiles: lunes a viernes, sin considerar feriados (RN-07). */
public final class DiasHabiles {

    public static final int PLAZO_PAGO_FISICO = 2;

    private DiasHabiles() {
    }

    /** Fin del segundo dia habil posterior a la fecha. Ejemplo: viernes -> martes a las 23:59:59. */
    public static LocalDateTime vencimientoPagoFisico(LocalDate desde) {
        LocalDate dia = desde;
        int contados = 0;
        while (contados < PLAZO_PAGO_FISICO) {
            dia = dia.plusDays(1);
            if (dia.getDayOfWeek() != DayOfWeek.SATURDAY && dia.getDayOfWeek() != DayOfWeek.SUNDAY) {
                contados++;
            }
        }
        return dia.atTime(23, 59, 59);
    }
}
