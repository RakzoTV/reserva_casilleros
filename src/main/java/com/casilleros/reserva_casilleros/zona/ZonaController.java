package com.casilleros.reserva_casilleros.zona;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.zona.dto.CreateZonaDTO;
import com.casilleros.reserva_casilleros.zona.dto.ResponseZonaDTO;
import com.casilleros.reserva_casilleros.zona.dto.UpdateZonaDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/zona")
@RequiredArgsConstructor
public class ZonaController {

    private final ZonaService zonaService;

    @GetMapping
    public ResponseEntity<List<ResponseZonaDTO>> findAll() {
        return ResponseEntity.ok(zonaService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResponseZonaDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(zonaService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ResponseZonaDTO> create(@Valid @RequestBody CreateZonaDTO dto) {
        return ResponseEntity.ok(zonaService.create(dto));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ResponseZonaDTO> update(@PathVariable Long id, @Valid @RequestBody UpdateZonaDTO dto) {
        return ResponseEntity.ok(zonaService.update(id, dto));
    }
}
