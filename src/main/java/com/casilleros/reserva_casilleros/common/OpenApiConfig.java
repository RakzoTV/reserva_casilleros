package com.casilleros.reserva_casilleros.common;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;

/** Documentacion de la API. Scalar la muestra en /api/docs; rutas y opciones en application.properties. */
@Configuration
public class OpenApiConfig {

    private static final String TOKEN = "token";

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Alquiler de casilleros")
                        .version("1.0")
                        .description("""
                                API para alquilar casilleros y controlar sus pagos.

                                **Para probar:** usa *Iniciar sesión*, copia el `token` de la respuesta y pégalo en \
                                *Autenticación*. Solo iniciar sesión y registrar estudiante funcionan sin token.

                                **Errores:** todos responden `{ estado, mensaje, errores }`. 400 dato inválido, \
                                401 sin sesión, 403 sin permiso, 404 no existe, 409 choca con el estado actual.
                                """))
                // Relativo: usa el mismo puerto donde se abrio la pagina
                .servers(List.of(new Server().url("/")))
                .tags(List.of(
                        etiqueta("Sesión", "Inicio de sesión y perfil"),
                        etiqueta("Estudiantes", "Cuentas de estudiantes"),
                        etiqueta("Estantes", "Los 9 estantes del plano"),
                        etiqueta("Casilleros", "Consulta, bloqueo de 5 minutos e inhabilitación"),
                        etiqueta("Alquileres", "Alquiler, deuda y liberación"),
                        etiqueta("Pagos", "Mensualidades, confirmación y anulación"),
                        etiqueta("Códigos", "Atención en caja con el código del estudiante"),
                        etiqueta("Zonas", "Precio mensual por zona"),
                        etiqueta("Configuración de cobro", "Mora y precio del candado"),
                        etiqueta("Métodos de pago", "QR y físico"),
                        etiqueta("Usuarios", "Todas las cuentas, incluidos los administradores"),
                        etiqueta("Auditoría", "Quién hizo qué, cuándo y por qué")))
                .components(new Components().addSecuritySchemes(TOKEN, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                // Todas piden token, salvo las marcadas con @SecurityRequirements
                .addSecurityItem(new SecurityRequirement().addList(TOKEN));
    }

    private static Tag etiqueta(String nombre, String descripcion) {
        return new Tag().name(nombre).description(descripcion);
    }
}
