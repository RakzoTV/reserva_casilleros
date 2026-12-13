package com.casilleros.reserva_casilleros.casillero.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseBloqueoDTO {

    private Long idCasillero;
    private Integer numero;
    private LocalDateTime bloqueadoHasta;
    private long segundosRestantes;
    private BigDecimal precioMensual;
    private BigDecimal precioCandado;
    private BigDecimal totalInicial;
}
