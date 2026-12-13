package com.casilleros.reserva_casilleros.estante;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.estante.dto.ResponseEstanteDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Estantes")
@RestController
@RequestMapping("/api/estante")
@RequiredArgsConstructor
public class EstanteController {

    private final EstanteService estanteService;

    @Operation(summary = "Listar estantes",
            description = "CU-03. Con su zona, precio y tamaño.")
    @GetMapping
    public ResponseEntity<List<ResponseEstanteDTO>> findAll() {
        return ResponseEntity.ok(estanteService.findAll());
    }
}
