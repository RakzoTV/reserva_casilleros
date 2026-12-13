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
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/pago")
@RequiredArgsConstructor
public class PagoController {

    private final PagoService pagoService;

    @GetMapping
    public ResponseEntity<List<ResponsePagoDTO>> findAll(@RequestParam(required = false) Long idEstudiante,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(pagoService.findAll(idEstudiante, usuario));
    }

    @PostMapping
    public ResponseEntity<ResponsePagoDTO> registrar(@Valid @RequestBody CreatePagoDTO dto,
            @RequestHeader("Idempotency-Key") UUID clave, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pagoService.registrar(dto, clave, usuario));
    }

    @PostMapping("/{id}/confirmacion")
    public ResponseEntity<ResponsePagoDTO> confirmar(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(pagoService.confirmar(id, usuario));
    }

    @PostMapping("/{id}/anulacion")
    public ResponseEntity<ResponsePagoDTO> anular(@PathVariable Long id, @Valid @RequestBody AnularPagoDTO dto,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(pagoService.anular(id, dto.getMotivo(), usuario));
    }
}
