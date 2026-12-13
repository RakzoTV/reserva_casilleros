package com.casilleros.reserva_casilleros.pago;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;

/** Lo usa el admin en caja con el codigo que muestra el estudiante. */
@RestController
@RequestMapping("/api/codigo")
@RequiredArgsConstructor
public class CodigoVerificacionController {

    private final PagoService pagoService;

    @GetMapping("/{valor}")
    public ResponseEntity<ResponsePagoDTO> findByCodigo(@PathVariable String valor) {
        return ResponseEntity.ok(pagoService.findByCodigo(valor));
    }

    @PostMapping("/{valor}/entrega")
    public ResponseEntity<ResponsePagoDTO> entregarCandado(@PathVariable String valor,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(pagoService.entregarCandado(valor, usuario));
    }
}
