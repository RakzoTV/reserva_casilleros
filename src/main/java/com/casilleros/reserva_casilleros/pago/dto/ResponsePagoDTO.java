package com.casilleros.reserva_casilleros.pago.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponsePagoDTO {

    private Long idPago;
    private Long idAlquiler;
    private Integer numeroCasillero;
    private Long idEstudiante;
    private String nombres;
    private String paterno;
    private BigDecimal monto;
    private EstadoPago estado;
    private LocalDateTime fecha;
    private String metodoPago;

    /** Limite para pagar en caja, solo si esta pendiente. */
    private LocalDateTime limitePendiente;

    private List<ResponseCodigoDTO> codigos;

    /** Deuda que queda despues de la operacion. Vacio en los listados. */
    private BigDecimal deudaRestante;
}
