package com.casilleros.reserva_casilleros.casillero;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.alquiler.AlquilerService;
import com.casilleros.reserva_casilleros.casillero.dto.BloqueoDTO;
import com.casilleros.reserva_casilleros.casillero.dto.CreateCasilleroDTO;
import com.casilleros.reserva_casilleros.casillero.dto.ResponseBloqueoDTO;
import com.casilleros.reserva_casilleros.casillero.dto.ResponseCasilleroDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/casillero")
@RequiredArgsConstructor
public class CasilleroController {

    private final CasilleroService casilleroService;
    private final AlquilerService alquilerService;

    @GetMapping
    public ResponseEntity<List<ResponseCasilleroDTO>> findAll() {
        return ResponseEntity.ok(casilleroService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResponseCasilleroDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(casilleroService.findById(id));
    }

    @PostMapping
    public ResponseEntity<ResponseCasilleroDTO> create(@Valid @RequestBody CreateCasilleroDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(casilleroService.create(dto));
    }

    @PostMapping("/{id}/bloqueo")
    public ResponseEntity<ResponseBloqueoDTO> bloquear(@PathVariable Long id,
            @RequestBody(required = false) BloqueoDTO dto, @AuthenticationPrincipal UsuarioAutenticado usuario) {
        Long idEstudiante = dto == null ? null : dto.getIdEstudiante();
        return ResponseEntity.ok(alquilerService.bloquear(id, idEstudiante, usuario));
    }
}
