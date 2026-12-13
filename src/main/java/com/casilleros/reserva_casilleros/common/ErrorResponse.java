package com.casilleros.reserva_casilleros.common;

import java.util.Map;

/** Formato unico de error de la API. "errores" detalla los campos invalidos, si los hay. */
public record ErrorResponse(int estado, String mensaje, Map<String, String> errores) {

    public ErrorResponse(int estado, String mensaje) {
        this(estado, mensaje, Map.of());
    }
}
