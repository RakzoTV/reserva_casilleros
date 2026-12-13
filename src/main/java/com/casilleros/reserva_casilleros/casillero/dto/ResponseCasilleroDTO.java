package com.casilleros.reserva_casilleros.casillero.dto;

import java.math.BigDecimal;

import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseCasilleroDTO {

    private Long idCasillero;
    private Integer numero;
    private Long idEstante;
    private Integer fila;
    private Integer columna;
    private Long idZona;
    private String zona;
    private BigDecimal precioMensual;
    private EstadoCasillero estado;
    /** Solo lo recibe el admin. */
    private String motivoInhabilitado;
}
