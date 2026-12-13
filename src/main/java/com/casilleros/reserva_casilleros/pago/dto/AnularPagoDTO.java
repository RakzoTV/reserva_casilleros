package com.casilleros.reserva_casilleros.pago.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
public class AnularPagoDTO {

    @NotBlank(message = "El motivo es obligatorio")
    @Size(max = 255, message = "Máximo 255 caracteres")
    private String motivo;
}
