package com.casilleros.reserva_casilleros.configuracioncobro.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
public class UpdateConfiguracionCobroDTO {

    @NotNull(message = "El monto de la mora es obligatorio")
    @DecimalMin(value = "0.00", message = "No puede ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Máximo 8 enteros y 2 decimales")
    private BigDecimal montoMora;

    @NotNull(message = "El precio del candado es obligatorio")
    @DecimalMin(value = "0.00", message = "No puede ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Máximo 8 enteros y 2 decimales")
    private BigDecimal precioCandado;
}
