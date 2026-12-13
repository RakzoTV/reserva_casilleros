package com.casilleros.reserva_casilleros.usuario;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.usuario.dto.CreateEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.dto.ResponseEstudianteDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Estudiantes")
@RestController
@RequestMapping("/api/estudiante")
@RequiredArgsConstructor
public class EstudianteController {

    private final EstudianteService estudianteService;

    @Operation(summary = "Registrar estudiante",
            description = "CU-01. Público. El rol siempre es ESTUDIANTE.")
    @SecurityRequirements
    @ApiResponse(responseCode = "201")
    @PostMapping
    public ResponseEntity<ResponseEstudianteDTO> create(@Valid @RequestBody CreateEstudianteDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(estudianteService.create(dto));
    }

    @Operation(summary = "Listar estudiantes",
            description = "Solo admin.")
    @GetMapping
    public ResponseEntity<List<ResponseEstudianteDTO>> findAll() {
        return ResponseEntity.ok(estudianteService.findAll());
    }

    @Operation(summary = "Ver un estudiante",
            description = "Solo admin.")
    @GetMapping("/{id}")
    public ResponseEntity<ResponseEstudianteDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(estudianteService.findById(id));
    }
}
