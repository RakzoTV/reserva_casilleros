package com.casilleros.reserva_casilleros.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
public class LoginDTO {

    @NotBlank(message = "El correo es obligatorio")
    private String correo;

    @NotBlank(message = "La contraseña es obligatoria")
    @ToString.Exclude
    private String password;
}
