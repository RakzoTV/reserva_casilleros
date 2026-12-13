package com.casilleros.reserva_casilleros.usuario.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
public class CreateEstudianteDTO {

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombres;

    @NotBlank(message = "El apellido paterno es obligatorio")
    @Size(max = 60, message = "Máximo 60 caracteres")
    private String paterno;

    @NotBlank(message = "El apellido materno es obligatorio")
    @Size(max = 60, message = "Máximo 60 caracteres")
    private String materno;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es válido")
    @Size(max = 150, message = "Máximo 150 caracteres")
    private String correo;

    // BCrypt admite hasta 72 bytes: 36 caracteres entran aunque lleven tildes
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 6, max = 36, message = "Debe tener entre 6 y 36 caracteres")
    @ToString.Exclude
    private String password;

    @Pattern(regexp = "^$|^[0-9+ ]{7,20}$", message = "El teléfono no es válido")
    private String telefono;

    @NotBlank(message = "El registro universitario es obligatorio")
    @Size(max = 20, message = "Máximo 20 caracteres")
    private String registro;
}
