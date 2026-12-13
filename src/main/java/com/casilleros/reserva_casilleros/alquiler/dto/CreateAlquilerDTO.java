package com.casilleros.reserva_casilleros.alquiler.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
public class CreateAlquilerDTO {

    @NotNull(message = "El casillero es obligatorio")
    private Long idCasillero;

    @NotNull(message = "El método de pago es obligatorio")
    private Long idMetodoPago;

    /** Solo lo envia el admin, para alquilar en caja. */
    private Long idEstudiante;
}
