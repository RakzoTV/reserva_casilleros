package com.casilleros.reserva_casilleros.casillero.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
public class CreateCasilleroDTO {

    @NotNull(message = "El número es obligatorio")
    @Positive(message = "El número debe ser mayor que cero")
    private Integer numero;

    @NotNull(message = "La zona es obligatoria")
    private Long idZona;
}
