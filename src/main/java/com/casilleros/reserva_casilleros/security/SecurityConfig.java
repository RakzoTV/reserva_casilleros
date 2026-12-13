package com.casilleros.reserva_casilleros.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
        return http
                // Sin cookies ni sesion en el servidor: el token viaja en la cabecera Authorization
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Publico
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/estudiante").permitAll()
                        // Cualquier usuario con sesion
                        .requestMatchers(HttpMethod.GET, "/api/auth/perfil", "/api/casillero/**", "/api/zona/**", "/api/estante",
                                "/api/configuracioncobro", "/api/metodopago", "/api/alquiler/*",
                                "/api/alquiler/*/deuda", "/api/pago").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/casillero/*/bloqueo", "/api/alquiler", "/api/pago").authenticated()
                        // Todo lo demas es del admin; cada modulo abre aqui lo que use el estudiante
                        .anyRequest().hasRole("ADMIN"))
                // Los errores 401 y 403 salen con el mismo formato que el resto (GlobalExceptionHandler)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> resolver.resolveException(req, res, null, ex))
                        .accessDeniedHandler((req, res, ex) -> resolver.resolveException(req, res, null, ex)))
                .addFilterBefore(new JwtFilter(jwtService), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
