package com.casilleros.reserva_casilleros.auth.dto;

import com.casilleros.reserva_casilleros.usuario.dto.ResponseUsuarioDTO;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseLoginDTO {

    @ToString.Exclude
    private String token;

    private ResponseUsuarioDTO usuario;
}
