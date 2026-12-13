package com.casilleros.reserva_casilleros.registroauditoria.dto;

import java.time.LocalDateTime;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseRegistroAuditoriaDTO {

    private Long idRegistroAuditoria;
    private String accion;
    private LocalDateTime fecha;
    private String motivo;
    private String entidad;
    private Long entidadId;
    private String usuario;
}
