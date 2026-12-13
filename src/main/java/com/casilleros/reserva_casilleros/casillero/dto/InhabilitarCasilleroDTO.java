package com.casilleros.reserva_casilleros.casillero.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
public class InhabilitarCasilleroDTO {

    @NotBlank(message = "El motivo es obligatorio")
    @Size(max = 255, message = "Máximo 255 caracteres")
    private String motivo;
}
