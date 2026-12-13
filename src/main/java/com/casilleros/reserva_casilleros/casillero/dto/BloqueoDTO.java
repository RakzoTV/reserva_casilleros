package com.casilleros.reserva_casilleros.casillero.dto;

import lombok.*;

@Data
public class BloqueoDTO {

    /** Solo lo envia el admin, para alquilar en caja. */
    private Long idEstudiante;
}
