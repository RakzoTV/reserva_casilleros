package com.casilleros.reserva_casilleros.common;

/** La solicitud es valida, pero choca con el estado actual de los datos (HTTP 409). */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
