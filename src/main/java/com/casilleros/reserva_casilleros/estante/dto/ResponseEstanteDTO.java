package com.casilleros.reserva_casilleros.estante.dto;

import java.math.BigDecimal;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseEstanteDTO {

    private Long idEstante;
    private String codigo;
    private Long idZona;
    private String zona;
    private BigDecimal precioMensual;
    private Integer filas;
    private Integer columnas;
}
