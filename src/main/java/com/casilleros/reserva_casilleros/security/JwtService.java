package com.casilleros.reserva_casilleros.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.casilleros.reserva_casilleros.usuario.entities.UsuarioEntity;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private static final String CLAIM_ROL = "rol";

    private final SecretKey clave;
    private final Duration duracion;

    public JwtService(@Value("${jwt.secret}") String secreto,
                      @Value("${jwt.duracion:8h}") Duration duracion) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.duracion = duracion;
    }

    public String generar(UsuarioEntity usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getIdUsuario().toString())
                .claim(CLAIM_ROL, usuario.getRol().getNombre().name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave)
                .compact();
    }

    /** Lanza JwtException o IllegalArgumentException si el token es invalido o vencio. */
    public UsuarioAutenticado validar(String token) {
        Claims datos = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
        return new UsuarioAutenticado(
                Long.valueOf(datos.getSubject()),
                NombreRol.valueOf(datos.get(CLAIM_ROL, String.class)));
    }
}
