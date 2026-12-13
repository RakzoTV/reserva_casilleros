package com.casilleros.reserva_casilleros.usuario;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.usuario.dto.CreateEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.dto.ResponseEstudianteDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/estudiante")
@RequiredArgsConstructor
public class EstudianteController {

    private final EstudianteService estudianteService;

    @PostMapping
    public ResponseEntity<ResponseEstudianteDTO> create(@Valid @RequestBody CreateEstudianteDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(estudianteService.create(dto));
    }

    @GetMapping
    public ResponseEntity<List<ResponseEstudianteDTO>> findAll() {
        return ResponseEntity.ok(estudianteService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResponseEstudianteDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(estudianteService.findById(id));
    }
}
