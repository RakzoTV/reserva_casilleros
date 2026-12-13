package com.casilleros.reserva_casilleros.configuracioncobro;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.configuracioncobro.dto.ResponseConfiguracionCobroDTO;
import com.casilleros.reserva_casilleros.configuracioncobro.dto.UpdateConfiguracionCobroDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Configuración de cobro")
@RestController
@RequestMapping("/api/configuracioncobro")
@RequiredArgsConstructor
public class ConfiguracionCobroController {

    private final ConfiguracionCobroService configuracionCobroService;

    @Operation(summary = "Ver mora y precio del candado")
    @GetMapping
    public ResponseEntity<ResponseConfiguracionCobroDTO> find() {
        return ResponseEntity.ok(configuracionCobroService.find());
    }

    @Operation(summary = "Cambiar mora y precio del candado",
            description = "CU-13. Solo admin.")
    @PutMapping
    public ResponseEntity<ResponseConfiguracionCobroDTO> update(@Valid @RequestBody UpdateConfiguracionCobroDTO dto) {
        return ResponseEntity.ok(configuracionCobroService.update(dto));
    }
}
