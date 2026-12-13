package com.casilleros.reserva_casilleros.usuario.dto;

import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseUsuarioDTO {

    private Long idUsuario;
    private String nombres;
    private String paterno;
    private String materno;
    private String correo;
    private String telefono;
    private NombreRol rol;
}
