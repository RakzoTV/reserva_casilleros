package com.casilleros.reserva_casilleros.security;

import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;

/** Datos del usuario que viajan en el token. Se obtiene con @AuthenticationPrincipal. */
public record UsuarioAutenticado(Long idUsuario, NombreRol rol) {

    public boolean esAdmin() {
        return rol == NombreRol.ADMIN;
    }
}
