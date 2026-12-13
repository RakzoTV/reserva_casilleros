package com.casilleros.reserva_casilleros.casillero;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.alquiler.AlquilerService;
import com.casilleros.reserva_casilleros.casillero.dto.BloqueoDTO;
import com.casilleros.reserva_casilleros.casillero.dto.InhabilitarCasilleroDTO;
import com.casilleros.reserva_casilleros.casillero.dto.ResponseBloqueoDTO;
import com.casilleros.reserva_casilleros.casillero.dto.ResponseCasilleroDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Casilleros")
@RestController
@RequestMapping("/api/casillero")
@RequiredArgsConstructor
public class CasilleroController {

    private final CasilleroService casilleroService;
    private final AlquilerService alquilerService;

    @Operation(summary = "Listar casilleros",
            description = "CU-03. Con su posición, precio y estado. El motivo de inhabilitación solo lo recibe el admin.")
    @GetMapping
    public ResponseEntity<List<ResponseCasilleroDTO>> findAll(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(casilleroService.findAll(usuario));
    }

    @Operation(summary = "Ver un casillero",
            description = "CU-03.")
    @GetMapping("/{id}")
    public ResponseEntity<ResponseCasilleroDTO> findById(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(casilleroService.findById(id, usuario));
    }

    @Operation(summary = "Bloquear 5 minutos para pagar",
            description = "CU-04, primer paso. Suelta el casillero que el estudiante tuviera bloqueado. El admin debe enviar idEstudiante; el estudiante no necesita cuerpo.")
    @PostMapping("/{id}/bloqueo")
    public ResponseEntity<ResponseBloqueoDTO> bloquear(@PathVariable Long id,
            @RequestBody(required = false) BloqueoDTO dto, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        Long idEstudiante = dto == null ? null : dto.getIdEstudiante();
        return ResponseEntity.ok(alquilerService.bloquear(id, idEstudiante, usuario));
    }

    @Operation(summary = "Inhabilitar casillero",
            description = "CU-12. Solo admin. Debe estar libre.")
    @PostMapping("/{id}/inhabilitacion")
    public ResponseEntity<ResponseCasilleroDTO> inhabilitar(@PathVariable Long id,
            @Valid @RequestBody InhabilitarCasilleroDTO dto, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(casilleroService.inhabilitar(id, dto.getMotivo(), usuario));
    }

    @Operation(summary = "Habilitar casillero",
            description = "CU-12. Solo admin. Vuelve a quedar libre.")
    @PostMapping("/{id}/habilitacion")
    public ResponseEntity<ResponseCasilleroDTO> habilitar(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(casilleroService.habilitar(id, usuario));
    }
}
