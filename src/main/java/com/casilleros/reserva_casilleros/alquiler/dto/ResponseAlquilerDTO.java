package com.casilleros.reserva_casilleros.alquiler.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseAlquilerDTO {

    private Long idAlquiler;
    private EstadoAlquiler estado;
    private LocalDate fechaInicio;
    private LocalDateTime venceReserva;
    private boolean candadoEntregado;
    private Long idCasillero;
    private Integer numeroCasillero;
    private String zona;
    private String estante;
    private Long idEstudiante;
    private String registro;
    private String nombres;
    private String paterno;

    /** Vacio en los listados. */
    private ResponsePagoDTO pagoInicial;
}
