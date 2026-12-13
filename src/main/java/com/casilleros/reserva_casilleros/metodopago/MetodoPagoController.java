package com.casilleros.reserva_casilleros.metodopago;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.metodopago.dto.ResponseMetodoPagoDTO;
import com.casilleros.reserva_casilleros.metodopago.dto.UpdateMetodoPagoDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Métodos de pago")
@RestController
@RequestMapping("/api/metodopago")
@RequiredArgsConstructor
public class MetodoPagoController {

    private final MetodoPagoService metodoPagoService;

    @Operation(summary = "Listar métodos de pago",
            description = "El estudiante solo ve los activos.")
    @GetMapping
    public ResponseEntity<List<ResponseMetodoPagoDTO>> findAll(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(metodoPagoService.findAll(usuario.rol() == NombreRol.ADMIN));
    }

    @Operation(summary = "Activar o desactivar un método",
            description = "CU-13. Solo admin.")
    @PatchMapping("/{id}")
    public ResponseEntity<ResponseMetodoPagoDTO> update(@PathVariable Long id, @Valid @RequestBody UpdateMetodoPagoDTO dto) {
        return ResponseEntity.ok(metodoPagoService.update(id, dto));
    }
}
