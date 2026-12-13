package com.casilleros.reserva_casilleros.pago;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Lo usa el admin en caja con el codigo que muestra el estudiante. */
@Tag(name = "Códigos")
@RestController
@RequestMapping("/api/codigo")
@RequiredArgsConstructor
public class CodigoVerificacionController {

    private final PagoService pagoService;

    @Operation(summary = "Buscar pago por código",
            description = "CU-09 y CU-10. Solo admin.")
    @GetMapping("/{valor}")
    public ResponseEntity<ResponsePagoDTO> findByCodigo(@PathVariable String valor) {
        return ResponseEntity.ok(pagoService.findByCodigo(valor));
    }

    @Operation(summary = "Entregar candado",
            description = "CU-10. Solo admin. Requiere un código de tipo RECOJO sin usar.")
    @PostMapping("/{valor}/entrega")
    public ResponseEntity<ResponsePagoDTO> entregarCandado(@PathVariable String valor,
            @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(pagoService.entregarCandado(valor, usuario));
    }
}
