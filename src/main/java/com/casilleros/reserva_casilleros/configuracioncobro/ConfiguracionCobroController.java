package com.casilleros.reserva_casilleros.configuracioncobro;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.configuracioncobro.dto.ResponseConfiguracionCobroDTO;
import com.casilleros.reserva_casilleros.configuracioncobro.dto.UpdateConfiguracionCobroDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/configuracioncobro")
@RequiredArgsConstructor
public class ConfiguracionCobroController {

    private final ConfiguracionCobroService configuracionCobroService;

    @GetMapping
    public ResponseEntity<ResponseConfiguracionCobroDTO> find() {
        return ResponseEntity.ok(configuracionCobroService.find());
    }

    @PutMapping
    public ResponseEntity<ResponseConfiguracionCobroDTO> update(@Valid @RequestBody UpdateConfiguracionCobroDTO dto) {
        return ResponseEntity.ok(configuracionCobroService.update(dto));
    }
}
