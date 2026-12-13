package com.casilleros.reserva_casilleros.auth;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.auth.dto.LoginDTO;
import com.casilleros.reserva_casilleros.auth.dto.ResponseLoginDTO;
import com.casilleros.reserva_casilleros.security.JwtService;
import com.casilleros.reserva_casilleros.usuario.UsuarioRepository;
import com.casilleros.reserva_casilleros.usuario.entities.UsuarioEntity;
import com.casilleros.reserva_casilleros.usuario.mapper.UsuarioMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /** CU-02. Mismo error si falla el correo o la contrasena, para no revelar que correos existen. */
    @Transactional(readOnly = true)
    public ResponseLoginDTO login(LoginDTO dto) {
        UsuarioEntity usuario = usuarioRepository.findByCorreo(UsuarioEntity.normalizarCorreo(dto.getCorreo()))
                .filter(u -> passwordEncoder.matches(dto.getPassword(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Credenciales incorrectas"));
        return new ResponseLoginDTO(jwtService.generar(usuario), usuarioMapper.toResponseDTO(usuario));
    }
}
