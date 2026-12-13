package com.casilleros.reserva_casilleros.estante;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.estante.dto.ResponseEstanteDTO;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/estante")
@RequiredArgsConstructor
public class EstanteController {

    private final EstanteService estanteService;

    @GetMapping
    public ResponseEntity<List<ResponseEstanteDTO>> findAll() {
        return ResponseEntity.ok(estanteService.findAll());
    }
}
