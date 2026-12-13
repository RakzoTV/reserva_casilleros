package com.casilleros.reserva_casilleros.alquiler.dto;

import jakarta.validation.constraints.Size;
import lombok.*;

@Data
public class LiberarAlquilerDTO {

    /** Opcional. */
    @Size(max = 255, message = "Máximo 255 caracteres")
    private String motivo;
}
