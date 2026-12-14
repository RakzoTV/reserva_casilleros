package com.casilleros.reserva_casilleros.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.casilleros.reserva_casilleros.usuario.dto.CreateEstudianteDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/** Que caracteres admite el registro de un estudiante. No necesita base de datos. */
class CreateEstudianteDTOTests {

    private static final Validator VALIDADOR = Validation.buildDefaultValidatorFactory().getValidator();

    private static CreateEstudianteDTO datos(String nombre, String registro) {
        CreateEstudianteDTO dto = new CreateEstudianteDTO();
        dto.setNombres(nombre);
        dto.setPaterno(nombre);
        dto.setMaterno(nombre);
        dto.setCorreo("ana@test.local");
        dto.setPassword("secreta1");
        dto.setRegistro(registro);
        return dto;
    }

    /** "campo: mensaje" de cada error. */
    private static Set<String> errores(CreateEstudianteDTO dto) {
        return VALIDADOR.validate(dto).stream()
                .map((ConstraintViolation<?> e) -> e.getPropertyPath() + ": " + e.getMessage())
                .collect(Collectors.toSet());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ana", "María José", "Ñuñez", "Pérez-Gómez", "D'Angelo", "Ma. Elena", "de la Cruz", " Ana "})
    void aceptaNombresReales(String nombre) {
        assertEquals(Set.of(), errores(datos(nombre, "R1001")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"=·/($$", "Juan123", "Ana_Rojas", "<b>Ana</b>", "Ana@", "-", "...", "123"})
    void rechazaSimbolosYNumerosEnLosNombres(String nombre) {
        assertEquals(Set.of("nombres: Solo se permiten letras", "paterno: Solo se permiten letras",
                "materno: Solo se permiten letras"), errores(datos(nombre, "R1001")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"219012345", "R1001", "abc", " R1001 "})
    void aceptaRegistroConLetrasYNumeros(String registro) {
        assertEquals(Set.of(), errores(datos("Ana", registro)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"R-1001", "R 1001", "R/1001", "$$$", "R.1", "R_1"})
    void rechazaSimbolosEnElRegistro(String registro) {
        assertEquals(Set.of("registro: Solo se permiten letras y números"), errores(datos("Ana", registro)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void vacioSoloDiceQueEsObligatorio(String vacio) {
        assertEquals(Set.of("nombres: Los nombres son obligatorios", "paterno: El apellido paterno es obligatorio",
                "materno: El apellido materno es obligatorio", "registro: El registro universitario es obligatorio"),
                errores(datos(vacio, vacio)));
    }
}
