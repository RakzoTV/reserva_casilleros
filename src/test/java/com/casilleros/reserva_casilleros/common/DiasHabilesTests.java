package com.casilleros.reserva_casilleros.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DiasHabilesTests {

    // 2026-12-07 es lunes
    @ParameterizedTest(name = "{0} vence {1}")
    @CsvSource({
        "2026-12-07, 2026-12-09", // lunes -> miercoles
        "2026-12-10, 2026-12-14", // jueves -> lunes
        "2026-12-11, 2026-12-15", // viernes -> martes
        "2026-12-12, 2026-12-15", // sabado -> martes
        "2026-12-13, 2026-12-15"  // domingo -> martes
    })
    void venceAlFinalDelSegundoDiaHabil(LocalDate desde, LocalDate vence) {
        LocalDateTime esperado = vence.atTime(23, 59, 59);
        assertEquals(esperado, DiasHabiles.vencimientoPagoFisico(desde));
    }
}
