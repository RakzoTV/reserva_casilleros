package com.casilleros.reserva_casilleros.metodopago.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
public class UpdateMetodoPagoDTO {

    @NotNull(message = "Indica si el método está activo")
    private Boolean activo;
}
