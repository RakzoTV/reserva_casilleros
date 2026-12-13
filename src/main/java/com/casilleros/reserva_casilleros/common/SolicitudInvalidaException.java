package com.casilleros.reserva_casilleros.common;

/** A la solicitud le falta un dato o no tiene sentido (HTTP 400). */
public class SolicitudInvalidaException extends RuntimeException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
