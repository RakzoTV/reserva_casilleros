package com.casilleros.reserva_casilleros.registroauditoria;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.registroauditoria.dto.ResponseRegistroAuditoriaDTO;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/registroauditoria")
@RequiredArgsConstructor
public class RegistroAuditoriaController {

    private final RegistroAuditoriaService registroAuditoriaService;

    @GetMapping
    public ResponseEntity<List<ResponseRegistroAuditoriaDTO>> findAll() {
        return ResponseEntity.ok(registroAuditoriaService.findAll());
    }
}
