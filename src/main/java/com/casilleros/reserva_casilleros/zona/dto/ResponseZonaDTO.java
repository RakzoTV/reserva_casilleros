package com.casilleros.reserva_casilleros.zona.dto;

import java.math.BigDecimal;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseZonaDTO {

    private Long idZona;
    private String nombre;
    private BigDecimal precioMensual;
}
