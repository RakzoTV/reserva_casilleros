package com.casilleros.reserva_casilleros.seed;

import java.math.BigDecimal;
import java.util.Iterator;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.configuracioncobro.ConfiguracionCobroRepository;
import com.casilleros.reserva_casilleros.configuracioncobro.entities.ConfiguracionCobroEntity;
import com.casilleros.reserva_casilleros.estante.EstanteRepository;
import com.casilleros.reserva_casilleros.estante.EstanteService;
import com.casilleros.reserva_casilleros.estante.entities.EstanteEntity;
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
    private static final int FILAS = 4;
    private static final int COLUMNAS = 10;

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final ZonaRepository zonaRepository;
    private final CasilleroRepository casilleroRepository;
    private final EstanteRepository estanteRepository;
    private final EstanteService estanteService;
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
        crearEstantes();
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
                    .materno("Sistema")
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

    /**
     * Los 9 estantes del plano, cada uno en una zona. Los casilleros que ya existian sin estante conservan su numero
     * y ocupan los primeros lugares de su zona; el resto se completa con casilleros nuevos.
     */
    private void crearEstantes() {
        if (estanteRepository.count() > 0) {
            return;
        }
        crearEstantesDe("Céntrica", "A", "B");
        crearEstantesDe("Intermedia", "C", "D", "E", "F");
        crearEstantesDe("Lejana", "G", "H", "I");
        estanteRepository.findAllByOrderByCodigoAsc().forEach(estanteService::completar);
    }

    private void crearEstantesDe(String nombreZona, String... codigos) {
        ZonaEntity zona = zonaRepository.findByNombreIgnoreCase(nombreZona).orElseThrow();
        Iterator<CasilleroEntity> sinLugar = casilleroRepository
                .findByEstanteIsNullAndZonaOrderByNumeroAsc(zona).iterator();
        for (String codigo : codigos) {
            EstanteEntity estante = estanteRepository.save(EstanteEntity.builder()
                    .codigo(codigo).zona(zona).filas(FILAS).columnas(COLUMNAS).build());
            for (int lugar = 0; lugar < FILAS * COLUMNAS && sinLugar.hasNext(); lugar++) {
                CasilleroEntity casillero = sinLugar.next();
                casillero.setEstante(estante);
                casillero.setFila(lugar / COLUMNAS + 1);
                casillero.setColumna(lugar % COLUMNAS + 1);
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
