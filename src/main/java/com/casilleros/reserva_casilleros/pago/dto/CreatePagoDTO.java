package com.casilleros.reserva_casilleros.pago.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;
import lombok.*;

/** Pago de mensualidades. El pago inicial se registra al crear el alquiler. */
@Data
public class CreatePagoDTO {

    @NotNull(message = "El alquiler es obligatorio")
    private Long idAlquiler;

    @NotNull(message = "El método de pago es obligatorio")
    private Long idMetodoPago;

    @NotNull(message = "El monto es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero")
    @Digits(integer = 8, fraction = 2, message = "Máximo 8 enteros y 2 decimales")
    private BigDecimal monto;
}
