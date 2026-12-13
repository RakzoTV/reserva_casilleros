package com.casilleros.reserva_casilleros.alquiler;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.alquiler.dto.CreateAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.LiberarAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseDeudaDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/alquiler")
@RequiredArgsConstructor
public class AlquilerController {

    private final AlquilerService alquilerService;

    @GetMapping
    public ResponseEntity<List<ResponseAlquilerDTO>> findAll() {
        return ResponseEntity.ok(alquilerService.findAll());
    }

    @GetMapping("/mio")
    public ResponseEntity<ResponseAlquilerDTO> findMio(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(alquilerService.findMio(usuario));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResponseAlquilerDTO> findById(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(alquilerService.findById(id, usuario));
    }

    @GetMapping("/{id}/deuda")
    public ResponseEntity<ResponseDeudaDTO> findDeuda(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(alquilerService.findDeuda(id, usuario));
    }

    @PostMapping
    public ResponseEntity<ResponseAlquilerDTO> create(@Valid @RequestBody CreateAlquilerDTO dto,
            @RequestHeader("Idempotency-Key") UUID clave, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alquilerService.create(dto, clave, usuario));
    }

    @PostMapping("/{id}/liberacion")
    public ResponseEntity<ResponseAlquilerDTO> liberar(@PathVariable Long id,
            @Valid @RequestBody(required = false) LiberarAlquilerDTO dto,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(alquilerService.liberar(id, dto == null ? null : dto.getMotivo(), usuario));
    }
}
