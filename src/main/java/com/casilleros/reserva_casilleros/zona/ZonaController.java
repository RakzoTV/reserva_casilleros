package com.casilleros.reserva_casilleros.zona;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.zona.dto.ResponseZonaDTO;
import com.casilleros.reserva_casilleros.zona.dto.UpdateZonaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Zonas")
@RestController
@RequestMapping("/api/zona")
@RequiredArgsConstructor
public class ZonaController {

    private final ZonaService zonaService;

    @Operation(summary = "Listar zonas")
    @GetMapping
    public ResponseEntity<List<ResponseZonaDTO>> findAll() {
        return ResponseEntity.ok(zonaService.findAll());
    }

    @Operation(summary = "Ver una zona")
    @GetMapping("/{id}")
    public ResponseEntity<ResponseZonaDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(zonaService.findById(id));
    }

    @Operation(summary = "Cambiar precio de la zona",
            description = "CU-13. Solo admin. Vale para las cuotas futuras.")
    @PatchMapping("/{id}")
    public ResponseEntity<ResponseZonaDTO> update(@PathVariable Long id, @Valid @RequestBody UpdateZonaDTO dto) {
        return ResponseEntity.ok(zonaService.update(id, dto));
    }
}
