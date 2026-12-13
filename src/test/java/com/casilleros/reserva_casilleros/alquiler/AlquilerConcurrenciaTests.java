package com.casilleros.reserva_casilleros.alquiler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.casilleros.reserva_casilleros.alquiler.dto.CreateAlquilerDTO;
import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.pago.PagoService;
import com.casilleros.reserva_casilleros.pago.dto.CreatePagoDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.EstudianteService;
import com.casilleros.reserva_casilleros.usuario.dto.CreateEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import com.casilleros.reserva_casilleros.zona.ZonaRepository;

/** Usa hilos reales, asi que guarda datos de verdad y los borra al terminar cada prueba. */
@SpringBootTest
class AlquilerConcurrenciaTests {

    private static final int HILOS = 8;
    private static final int NUMERO = 900003;

    @Autowired private AlquilerService alquilerService;
    @Autowired private CasilleroRepository casilleroRepository;
    @Autowired private EstudianteService estudianteService;
    @Autowired private MetodoPagoRepository metodoPagoRepository;
    @Autowired private ZonaRepository zonaRepository;
    @Autowired private PagoService pagoService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private Clock clock;

    private final List<UsuarioAutenticado> estudiantes = new ArrayList<>();
    private Long casillero;

    @BeforeEach
    void preparar() {
        limpiar();
        for (int i = 0; i < HILOS; i++) {
            CreateEstudianteDTO dto = new CreateEstudianteDTO();
            dto.setNombres("Hilo " + i);
            dto.setPaterno("Prueba");
            dto.setMaterno("Prueba");
            dto.setCorreo("hilo" + i + ".concurrencia@test.local");
            dto.setPassword("secreta1");
            dto.setRegistro("TEST-HILO-" + i);
            estudiantes.add(new UsuarioAutenticado(estudianteService.create(dto).getIdUsuario(), NombreRol.ESTUDIANTE));
        }
        // Sin estante, para no cambiar el plano real
        casillero = casilleroRepository.save(CasilleroEntity.builder()
                .numero(NUMERO).zona(zonaRepository.findAllByOrderByIdZonaAsc().get(0)).build()).getIdCasillero();
    }

    @AfterEach
    void limpiar() {
        String alquileres = "(select id_alquiler from alquiler where id_casillero in (select id_casillero from casillero where numero = " + NUMERO + "))";
        String pagos = "(select id_pago from pago where id_alquiler in " + alquileres + ")";
        String usuarios = "(select id_usuario from usuario where correo like 'hilo%.concurrencia@test.local')";
        jdbc.update("delete from codigo_verificacion where id_pago in " + pagos);
        jdbc.update("delete from detalle_pago where id_pago in " + pagos);
        jdbc.update("delete from pago where id_alquiler in " + alquileres);
        jdbc.update("delete from cuota where id_alquiler in " + alquileres);
        jdbc.update("delete from alquiler where id_alquiler in " + alquileres);
        jdbc.update("delete from casillero where numero = " + NUMERO);
        jdbc.update("delete from registro_auditoria where id_usuario in " + usuarios);
        jdbc.update("delete from estudiante where id_usuario in " + usuarios);
        jdbc.update("delete from usuario where id_usuario in " + usuarios);
    }

    /** Ejecuta todas las tareas a la vez; las que chocan con otra devuelven null. */
    private <T> List<T> aLaVez(List<Callable<T>> tareas) throws Exception {
        CountDownLatch salida = new CountDownLatch(1);
        try (ExecutorService hilos = Executors.newFixedThreadPool(tareas.size())) {
            List<Future<T>> futuros = new ArrayList<>();
            for (Callable<T> tarea : tareas) {
                futuros.add(hilos.submit(() -> {
                    salida.await();
                    try {
                        return tarea.call();
                    } catch (ConflictoException ex) {
                        return null;
                    }
                }));
            }
            salida.countDown();
            List<T> resultados = new ArrayList<>();
            for (Future<T> futuro : futuros) {
                resultados.add(futuro.get());
            }
            return resultados;
        }
    }

    @Test
    void soloUnoObtieneElCasillero() throws Exception {
        List<Callable<Long>> tareas = new ArrayList<>();
        for (UsuarioAutenticado estudiante : estudiantes) {
            tareas.add(() -> alquilerService.bloquear(casillero, null, estudiante).getIdCasillero());
        }
        assertEquals(1, aLaVez(tareas).stream().filter(casillero::equals).count());
    }

    @Test
    void reintentosSimultaneosCreanUnSoloAlquiler() throws Exception {
        UsuarioAutenticado estudiante = estudiantes.get(0);
        alquilerService.bloquear(casillero, null, estudiante);
        CreateAlquilerDTO dto = new CreateAlquilerDTO();
        dto.setIdCasillero(casillero);
        dto.setIdMetodoPago(metodoPagoRepository.findAllByOrderByIdMetodoPagoAsc().get(0).getIdMetodoPago());
        UUID clave = UUID.randomUUID();

        List<Callable<Long>> tareas = new ArrayList<>();
        for (int i = 0; i < HILOS; i++) {
            tareas.add(() -> alquilerService.create(dto, clave, estudiante).getIdAlquiler());
        }
        List<Long> ids = aLaVez(tareas);
        assertEquals(1, ids.stream().distinct().count());
        assertEquals(1, jdbc.queryForObject("select count(*) from alquiler where id_casillero = ?", Integer.class, casillero));
        assertEquals(1, jdbc.queryForObject("select count(*) from pago where id_alquiler = ?", Integer.class, ids.get(0)));
    }

    @Test
    void pagosSimultaneosNoSuperanLaDeuda() throws Exception {
        UsuarioAutenticado estudiante = estudiantes.get(0);
        alquilerService.bloquear(casillero, null, estudiante);
        CreateAlquilerDTO alquiler = new CreateAlquilerDTO();
        alquiler.setIdCasillero(casillero);
        alquiler.setIdMetodoPago(metodoPagoRepository.findAllByOrderByIdMetodoPagoAsc().get(0).getIdMetodoPago());
        Long idAlquiler = alquilerService.create(alquiler, UUID.randomUUID(), estudiante).getIdAlquiler();
        LocalDate periodo = LocalDate.now(clock).minusDays(1);
        jdbc.update("""
                insert into cuota (id_alquiler, tipo, periodo, fecha_vencimiento, monto, mora, creado_en, actualizado_en)
                values (?, 'MENSUALIDAD', ?, ?, 30, 0, now(), now())
                """, idAlquiler, periodo, periodo.plusDays(5));

        CreatePagoDTO pago = new CreatePagoDTO();
        pago.setIdAlquiler(idAlquiler);
        pago.setIdMetodoPago(alquiler.getIdMetodoPago());
        pago.setMonto(new BigDecimal("30.00"));
        List<Callable<Long>> tareas = new ArrayList<>();
        for (int i = 0; i < HILOS; i++) {
            tareas.add(() -> pagoService.registrar(pago, UUID.randomUUID(), estudiante).getIdPago());
        }
        assertEquals(1, aLaVez(tareas).stream().filter(Objects::nonNull).count());
    }
}
