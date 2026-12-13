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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Alquileres")
@RestController
@RequestMapping("/api/alquiler")
@RequiredArgsConstructor
public class AlquilerController {

    private final AlquilerService alquilerService;

    @Operation(summary = "Listar alquileres",
            description = "Solo admin.")
    @GetMapping
    public ResponseEntity<List<ResponseAlquilerDTO>> findAll() {
        return ResponseEntity.ok(alquilerService.findAll());
    }

    @Operation(summary = "Ver mi alquiler",
            description = "Solo estudiante. El vigente o, si no tiene, el terminado que aún debe.")
    @GetMapping("/mio")
    public ResponseEntity<ResponseAlquilerDTO> findMio(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(alquilerService.findMio(usuario));
    }

    @Operation(summary = "Ver un alquiler",
            description = "El estudiante solo puede ver los suyos.")
    @GetMapping("/{id}")
    public ResponseEntity<ResponseAlquilerDTO> findById(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(alquilerService.findById(id, usuario));
    }

    @Operation(summary = "Consultar deuda",
            description = "CU-07. Cuotas con saldo, mora y total. Con total 0 no hay deuda.")
    @GetMapping("/{id}/deuda")
    public ResponseEntity<ResponseDeudaDTO> findDeuda(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(alquilerService.findDeuda(id, usuario));
    }

    @Operation(summary = "Alquilar casillero",
            description = "CU-04, segundo paso. Requiere el bloqueo vigente. Por QR o en caja queda ACTIVO; con pago físico del estudiante queda RESERVADO 2 días hábiles. El admin debe enviar idEstudiante. Repetir la misma Idempotency-Key devuelve el mismo alquiler.")
    @ApiResponse(responseCode = "201")
    @PostMapping
    public ResponseEntity<ResponseAlquilerDTO> create(@Valid @RequestBody CreateAlquilerDTO dto,
            @RequestHeader("Idempotency-Key") UUID clave, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alquilerService.create(dto, clave, usuario));
    }

    @Operation(summary = "Liberar casillero",
            description = "CU-14. Solo admin. Sin deuda o con 2 mensualidades vencidas. El motivo es opcional.")
    @PostMapping("/{id}/liberacion")
    public ResponseEntity<ResponseAlquilerDTO> liberar(@PathVariable Long id,
            @Valid @RequestBody(required = false) LiberarAlquilerDTO dto,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(alquilerService.liberar(id, dto == null ? null : dto.getMotivo(), usuario));
    }
}
