package com.casilleros.reserva_casilleros.pago;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.pago.dto.AnularPagoDTO;
import com.casilleros.reserva_casilleros.pago.dto.CreatePagoDTO;
import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Pagos")
@RestController
@RequestMapping("/api/pago")
@RequiredArgsConstructor
public class PagoController {

    private final PagoService pagoService;

    @Operation(summary = "Historial de pagos",
            description = "CU-08. El estudiante ve los suyos. El admin ve todos, o los de un estudiante con idEstudiante.")
    @GetMapping
    public ResponseEntity<List<ResponsePagoDTO>> findAll(@RequestParam(required = false) Long idEstudiante,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(pagoService.findAll(idEstudiante, usuario));
    }

    @Operation(summary = "Pagar mensualidades",
            description = "CU-05. Total o parcial: cubre primero la cuota más antigua. El pago inicial no va aquí, se registra al alquilar. Repetir la misma Idempotency-Key devuelve el mismo pago.")
    @ApiResponse(responseCode = "201")
    @PostMapping
    public ResponseEntity<ResponsePagoDTO> registrar(@Valid @RequestBody CreatePagoDTO dto,
            @RequestHeader("Idempotency-Key") UUID clave, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pagoService.registrar(dto, clave, usuario));
    }

    @Operation(summary = "Confirmar pago físico",
            description = "CU-09. Solo admin. Si es el pago inicial, el alquiler empieza hoy y se genera el código de recojo.")
    @PostMapping("/{id}/confirmacion")
    public ResponseEntity<ResponsePagoDTO> confirmar(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(pagoService.confirmar(id, usuario));
    }

    @Operation(summary = "Anular pago",
            description = "CU-11. Solo admin. Anular el pago inicial cancela el alquiler; no se puede si el candado ya se entregó.")
    @PostMapping("/{id}/anulacion")
    public ResponseEntity<ResponsePagoDTO> anular(@PathVariable Long id, @Valid @RequestBody AnularPagoDTO dto,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(pagoService.anular(id, dto.getMotivo(), usuario));
    }
}
