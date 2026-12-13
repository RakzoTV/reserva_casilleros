package com.casilleros.reserva_casilleros.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.casilleros.reserva_casilleros.auth.dto.LoginDTO;
import com.casilleros.reserva_casilleros.auth.dto.ResponseLoginDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.UsuarioService;
import com.casilleros.reserva_casilleros.usuario.dto.ResponseUsuarioDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Sesión")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UsuarioService usuarioService;

    @Operation(summary = "Iniciar sesión",
            description = "CU-02. Público. Devuelve el token: cópialo en \"Autenticación\" para usar las demás rutas. Dura 8 horas.")
    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<ResponseLoginDTO> login(@Valid @RequestBody LoginDTO dto) {
        return ResponseEntity.ok(authService.login(dto));
    }

    @Operation(summary = "Ver mi perfil",
            description = "Datos del usuario que inició sesión.")
    @GetMapping("/perfil")
    public ResponseEntity<ResponseUsuarioDTO> perfil(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ResponseEntity.ok(usuarioService.findById(usuario.idUsuario()));
    }
}
