package com.casilleros.reserva_casilleros.metodopago.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseMetodoPagoDTO {

    private Long idMetodoPago;
    private String nombre;
    private boolean requiereConfirmacion;
    private boolean generaReserva;
    private boolean activo;
}
