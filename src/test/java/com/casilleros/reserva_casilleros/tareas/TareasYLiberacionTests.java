package com.casilleros.reserva_casilleros.tareas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.alquiler.AlquilerRepository;
import com.casilleros.reserva_casilleros.alquiler.AlquilerService;
import com.casilleros.reserva_casilleros.alquiler.CuotaRepository;
import com.casilleros.reserva_casilleros.alquiler.dto.CreateAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.configuracioncobro.ConfiguracionCobroService;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.pago.PagoRepository;
import com.casilleros.reserva_casilleros.pago.PagoService;
import com.casilleros.reserva_casilleros.pago.dto.CreatePagoDTO;
import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;
import com.casilleros.reserva_casilleros.registroauditoria.RegistroAuditoriaService;
import com.casilleros.reserva_casilleros.registroauditoria.dto.ResponseRegistroAuditoriaDTO;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.EstudianteService;
import com.casilleros.reserva_casilleros.usuario.UsuarioRepository;
import com.casilleros.reserva_casilleros.usuario.dto.CreateEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import com.casilleros.reserva_casilleros.zona.ZonaRepository;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;

/** Mensualidad de 30 Bs y mora de 5 Bs. Usa la base configurada; @Transactional deshace los datos. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TareasYLiberacionTests {

    @Autowired private MockMvc mvc;
    @Autowired private TareasService tareasService;
    @Autowired private AlquilerService alquilerService;
    @Autowired private AlquilerRepository alquilerRepository;
    @Autowired private CasilleroRepository casilleroRepository;
    @Autowired private ConfiguracionCobroService configuracionCobroService;
    @Autowired private CuotaRepository cuotaRepository;
    @Autowired private EstudianteService estudianteService;
    @Autowired private MetodoPagoRepository metodoPagoRepository;
    @Autowired private PagoRepository pagoRepository;
    @Autowired private PagoService pagoService;
    @Autowired private RegistroAuditoriaService registroAuditoriaService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ZonaRepository zonaRepository;
    @Autowired private Clock clock;

    private UsuarioAutenticado ana;
    private UsuarioAutenticado admin;
    private ZonaEntity zona;
    private Long casillero;
    private MetodoPagoEntity qr;
    private MetodoPagoEntity fisico;
    private LocalDate hoy;

    @BeforeEach
    void preparar() {
        hoy = LocalDate.now(clock);
        CreateEstudianteDTO dto = new CreateEstudianteDTO();
        dto.setNombres("Ana");
        dto.setPaterno("Prueba");
        dto.setMaterno("Prueba");
        dto.setCorreo("ana.tareas@test.local");
        dto.setPassword("secreta1");
        dto.setRegistro("TEST-TAREAS");
        ana = new UsuarioAutenticado(estudianteService.create(dto).getIdUsuario(), NombreRol.ESTUDIANTE);
        admin = new UsuarioAutenticado(usuarioRepository.findByCorreo("admin@gmail.com").orElseThrow().getIdUsuario(), NombreRol.ADMIN);
        configuracionCobroService.vigente().setMontoMora(new BigDecimal("5.00"));
        zona = zonaRepository.save(ZonaEntity.builder()
                .nombre("Zona de prueba").precioMensual(new BigDecimal("30.00")).build());
        casillero = casilleroRepository.save(CasilleroEntity.builder().numero(900001).zona(zona).build()).getIdCasillero();
        qr = metodoPagoRepository.save(MetodoPagoEntity.builder().nombre("QR prueba").build());
        fisico = metodoPagoRepository.save(MetodoPagoEntity.builder()
                .nombre("Fisico prueba").requiereConfirmacion(true).generaReserva(true).build());
    }

    private ResponseAlquilerDTO alquilar(MetodoPagoEntity metodo) {
        alquilerService.bloquear(casillero, null, ana);
        CreateAlquilerDTO dto = new CreateAlquilerDTO();
        dto.setIdCasillero(casillero);
        dto.setIdMetodoPago(metodo.getIdMetodoPago());
        return alquilerService.create(dto, UUID.randomUUID(), ana);
    }

    /** Alquiler pagado con QR, como si hubiera empezado en la fecha indicada. */
    private Long alquilerDesde(LocalDate inicio) {
        Long id = alquilar(qr).getIdAlquiler();
        alquiler(id).setFechaInicio(inicio);
        alquiler(id).getCuotas().forEach(c -> c.emitir(inicio));
        return id;
    }

    private AlquilerEntity alquiler(Long id) {
        return alquilerRepository.findById(id).orElseThrow();
    }

    private EstadoCasillero estadoCasillero() {
        return casilleroRepository.findById(casillero).orElseThrow().getEstado();
    }

    private List<CuotaEntity> mensualidades(Long id) {
        return cuotaRepository.findByAlquilerOrderByPeriodoAscIdCuotaAsc(alquiler(id)).stream()
                .filter(c -> c.getTipo() == TipoCuota.MENSUALIDAD).toList();
    }

    private static void assertMonto(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + ", real " + real);
    }

    @Test
    void reservaVencidaSeCancelaYLiberaElCasillero() {
        ResponseAlquilerDTO reserva = alquilar(fisico);
        Long id = reserva.getIdAlquiler();
        LocalDateTime limite = reserva.getVenceReserva();

        tareasService.ponerAlDia(id, limite);
        assertEquals(EstadoAlquiler.RESERVADO, alquiler(id).getEstado());
        assertEquals(EstadoCasillero.RESERVADO, estadoCasillero());

        tareasService.ponerAlDia(id, limite.plusSeconds(1));
        assertEquals(EstadoAlquiler.CANCELADO, alquiler(id).getEstado());
        assertEquals(EstadoCasillero.LIBRE, estadoCasillero());
        assertEquals(EstadoPago.ANULADO,
                pagoRepository.findById(reserva.getPagoInicial().getIdPago()).orElseThrow().getEstado());

        ResponseRegistroAuditoriaDTO registro = registroAuditoriaService.findAll().get(0);
        assertEquals("ALQUILER_CANCELADO", registro.getAccion());
        assertNull(registro.getUsuario());
    }

    @Test
    void emiteUnaCuotaPorMesSinDuplicarlas() {
        Long id = alquilerDesde(LocalDate.of(2026, 1, 31));
        tareasService.ponerAlDia(id, LocalDateTime.of(2026, 2, 27, 0, 5));
        assertEquals(1, mensualidades(id).size());

        zonaRepository.findById(zona.getIdZona()).orElseThrow().setPrecioMensual(new BigDecimal("45.00"));
        tareasService.ponerAlDia(id, LocalDateTime.of(2026, 3, 31, 0, 5));
        tareasService.ponerAlDia(id, LocalDateTime.of(2026, 3, 31, 0, 5));
        List<CuotaEntity> cuotas = mensualidades(id);
        assertEquals(List.of(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31)),
                cuotas.stream().map(CuotaEntity::getPeriodo).toList());
        // El precio nuevo no altera la cuota anterior
        assertMonto("30", cuotas.get(0).getMonto());
        assertMonto("45", cuotas.get(2).getMonto());
        // La cuota del 28/02 vencio el 05/03; la del 31/03 sigue en plazo y la primera ya estaba pagada
        assertMonto("0", cuotas.get(0).getMora());
        assertMonto("5", cuotas.get(1).getMora());
        assertMonto("0", cuotas.get(2).getMora());
    }

    @Test
    void moraSeAplicaUnaSolaVez() {
        Long id = alquilerDesde(LocalDate.of(2026, 1, 10));
        tareasService.ponerAlDia(id, LocalDateTime.of(2026, 2, 15, 23, 59));
        assertMonto("0", mensualidades(id).get(1).getMora());
        tareasService.ponerAlDia(id, LocalDateTime.of(2026, 2, 16, 0, 5));
        tareasService.ponerAlDia(id, LocalDateTime.of(2026, 2, 17, 0, 5));
        assertMonto("5", mensualidades(id).get(1).getMora());
    }

    @Test
    void mensualidadFisicaVencidaSeAnulaSinLiberarElCasillero() {
        // La cuota del mes se emitio hace 5 dias: hoy es el ultimo dia sin mora
        Long id = alquilerDesde(hoy.minusMonths(1).minusDays(5));
        CuotaEntity cuota = CuotaEntity.builder().alquiler(alquiler(id)).tipo(TipoCuota.MENSUALIDAD)
                .monto(new BigDecimal("30.00")).build();
        cuota.emitir(alquiler(id).getFechaInicio().plusMonths(1));
        cuota.setFechaVencimiento(hoy);
        cuotaRepository.save(cuota);
        CreatePagoDTO dto = new CreatePagoDTO();
        dto.setIdAlquiler(id);
        dto.setIdMetodoPago(fisico.getIdMetodoPago());
        dto.setMonto(new BigDecimal("30.00"));
        ResponsePagoDTO pago = pagoService.registrar(dto, UUID.randomUUID(), ana);

        tareasService.ponerAlDia(id, pago.getLimitePendiente());
        assertEquals(EstadoPago.PENDIENTE, pagoRepository.findById(pago.getIdPago()).orElseThrow().getEstado());
        assertMonto("0", cuota.getMora());

        tareasService.ponerAlDia(id, pago.getLimitePendiente().plusSeconds(1));
        assertEquals(EstadoPago.ANULADO, pagoRepository.findById(pago.getIdPago()).orElseThrow().getEstado());
        assertEquals(EstadoAlquiler.ACTIVO, alquiler(id).getEstado());
        assertEquals(EstadoCasillero.OCUPADO, estadoCasillero());
        assertMonto("5", cuota.getMora());
    }

    @Test
    void sinDeudaSeLibera() {
        Long id = alquilar(qr).getIdAlquiler();
        assertEquals(EstadoAlquiler.FINALIZADO, alquilerService.liberar(id, " Ya no lo usa ", admin).getEstado());
        assertEquals(EstadoCasillero.LIBRE, estadoCasillero());
        ResponseRegistroAuditoriaDTO registro = registroAuditoriaService.findAll().get(0);
        assertEquals("CASILLERO_LIBERADO", registro.getAccion());
        assertEquals("Ya no lo usa", registro.getMotivo());
        assertThrows(ConflictoException.class, () -> alquilerService.liberar(id, null, admin));
    }

    @Test
    void conUnaCuotaVencidaNoSeLibera() {
        Long id = alquilerDesde(hoy.minusMonths(1).minusDays(10));
        assertThrows(ConflictoException.class, () -> alquilerService.liberar(id, null, admin));
        assertEquals(EstadoCasillero.OCUPADO, estadoCasillero());
    }

    @Test
    void conDosCuotasVencidasSeLiberaYLaDeudaSeConserva() {
        Long id = alquilerDesde(hoy.minusMonths(2).minusDays(10));
        alquilerService.liberar(id, null, admin);
        assertEquals(EstadoCasillero.LIBRE, estadoCasillero());
        assertMonto("70", alquilerService.findDeuda(id, ana).getTotal());
        // Un alquiler terminado no sigue generando mensualidades
        tareasService.ponerAlDia(id, hoy.plusMonths(3).atStartOfDay());
        assertMonto("70", alquilerService.findDeuda(id, ana).getTotal());
    }

    @Test
    void unaReservaNoSeLibera() {
        Long id = alquilar(fisico).getIdAlquiler();
        assertThrows(ConflictoException.class, () -> alquilerService.liberar(id, null, admin));
    }

    private RequestPostProcessor sesion(UsuarioAutenticado usuario) {
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol().name()))));
    }

    @Test
    void soloElAdminLibera() throws Exception {
        String ruta = "/api/alquiler/" + alquilar(qr).getIdAlquiler() + "/liberacion";
        mvc.perform(post(ruta).with(sesion(ana))).andExpect(status().isForbidden());
        mvc.perform(post(ruta).with(sesion(admin))).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("FINALIZADO"));
    }
}
