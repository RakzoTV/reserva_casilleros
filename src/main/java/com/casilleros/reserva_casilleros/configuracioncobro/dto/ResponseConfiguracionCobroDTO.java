package com.casilleros.reserva_casilleros.configuracioncobro.dto;

import java.math.BigDecimal;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseConfiguracionCobroDTO {

    private BigDecimal montoMora;
    private BigDecimal precioCandado;
}
