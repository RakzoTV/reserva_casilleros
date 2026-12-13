package com.casilleros.reserva_casilleros.registroauditoria;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.registroauditoria.dto.ResponseRegistroAuditoriaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Auditoría")
@RestController
@RequestMapping("/api/registroauditoria")
@RequiredArgsConstructor
public class RegistroAuditoriaController {

    private final RegistroAuditoriaService registroAuditoriaService;

    @Operation(summary = "Listar registros de auditoría",
            description = "Solo admin. Sin usuario cuando lo hizo el sistema.")
    @GetMapping
    public ResponseEntity<List<ResponseRegistroAuditoriaDTO>> findAll() {
        return ResponseEntity.ok(registroAuditoriaService.findAll());
    }
}
