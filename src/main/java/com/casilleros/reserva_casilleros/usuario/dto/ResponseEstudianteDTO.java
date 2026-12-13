package com.casilleros.reserva_casilleros.usuario.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseEstudianteDTO {

    private Long idEstudiante;
    private Long idUsuario;
    private String registro;
    private String nombres;
    private String paterno;
    private String materno;
    private String correo;
    private String telefono;
}
