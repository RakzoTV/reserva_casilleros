package com.casilleros.reserva_casilleros.seed;

import java.math.BigDecimal;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.configuracioncobro.ConfiguracionCobroRepository;
import com.casilleros.reserva_casilleros.configuracioncobro.entities.ConfiguracionCobroEntity;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.usuario.RolRepository;
import com.casilleros.reserva_casilleros.usuario.UsuarioRepository;
import com.casilleros.reserva_casilleros.usuario.entities.RolEntity;
import com.casilleros.reserva_casilleros.usuario.entities.UsuarioEntity;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import com.casilleros.reserva_casilleros.zona.ZonaRepository;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;
import lombok.RequiredArgsConstructor;

/** Crea los datos minimos al arrancar. Solo inserta lo que falta: no modifica lo existente. */
@Component
@RequiredArgsConstructor
public class DatosInicialesSeeder implements ApplicationRunner {

    // Credenciales de desarrollo
    private static final String ADMIN_CORREO = "admin@gmail.com";
    private static final String ADMIN_PASSWORD = "123456";
    private static final int CASILLEROS_POR_ZONA = 10;

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final ZonaRepository zonaRepository;
    private final CasilleroRepository casilleroRepository;
    private final ConfiguracionCobroRepository configuracionCobroRepository;
    private final MetodoPagoRepository metodoPagoRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        crearRolesYAdmin();
        crearZona("Céntrica", "40.00");
        crearZona("Intermedia", "30.00");
        crearZona("Lejana", "25.00");
        crearCasilleros("Céntrica", "Intermedia", "Lejana");
        crearConfiguracion("5.00", "20.00");
        crearMetodoPago("QR", false);
        crearMetodoPago("Físico", true);
    }

    private void crearRolesYAdmin() {
        for (NombreRol nombre : NombreRol.values()) {
            if (rolRepository.findByNombre(nombre).isEmpty()) {
                rolRepository.save(RolEntity.builder().nombre(nombre).build());
            }
        }
        if (!usuarioRepository.existsByCorreo(ADMIN_CORREO)) {
            usuarioRepository.save(UsuarioEntity.builder()
                    .nombres("Administrador")
                    .paterno("Inicial")
                    .correo(ADMIN_CORREO)
                    .passwordHash(passwordEncoder.encode(ADMIN_PASSWORD))
                    .rol(rolRepository.findByNombre(NombreRol.ADMIN).orElseThrow())
                    .build());
        }
    }

    private void crearZona(String nombre, String precioMensual) {
        if (!zonaRepository.existsByNombreIgnoreCase(nombre)) {
            zonaRepository.save(ZonaEntity.builder()
                    .nombre(nombre)
                    .precioMensual(new BigDecimal(precioMensual))
                    .build());
        }
    }

    /** Casilleros de ejemplo, numerados de corrido. Solo si aun no hay ninguno. */
    private void crearCasilleros(String... zonas) {
        if (casilleroRepository.count() > 0) {
            return;
        }
        int numero = 1;
        for (String nombre : zonas) {
            ZonaEntity zona = zonaRepository.findByNombreIgnoreCase(nombre).orElseThrow();
            for (int i = 0; i < CASILLEROS_POR_ZONA; i++) {
                casilleroRepository.save(CasilleroEntity.builder().numero(numero++).zona(zona).build());
            }
        }
    }

    private void crearConfiguracion(String montoMora, String precioCandado) {
        if (configuracionCobroRepository.count() == 0) {
            configuracionCobroRepository.save(ConfiguracionCobroEntity.builder()
                    .montoMora(new BigDecimal(montoMora))
                    .precioCandado(new BigDecimal(precioCandado))
                    .build());
        }
    }

    /** El pago fisico lo confirma el admin y, si es el primero, reserva el casillero. */
    private void crearMetodoPago(String nombre, boolean fisico) {
        if (!metodoPagoRepository.existsByNombre(nombre)) {
            metodoPagoRepository.save(MetodoPagoEntity.builder()
                    .nombre(nombre)
                    .requiereConfirmacion(fisico)
                    .generaReserva(fisico)
                    .build());
        }
    }
}
