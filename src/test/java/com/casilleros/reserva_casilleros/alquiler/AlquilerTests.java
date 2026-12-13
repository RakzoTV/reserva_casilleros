package com.casilleros.reserva_casilleros.alquiler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.alquiler.dto.CreateAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.dto.ResponseBloqueoDTO;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.common.DiasHabiles;
import com.casilleros.reserva_casilleros.common.SolicitudInvalidaException;
import com.casilleros.reserva_casilleros.configuracioncobro.ConfiguracionCobroService;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;
import com.casilleros.reserva_casilleros.pago.enums.TipoCodigo;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.EstudianteRepository;
import com.casilleros.reserva_casilleros.usuario.EstudianteService;
import com.casilleros.reserva_casilleros.usuario.UsuarioRepository;
import com.casilleros.reserva_casilleros.usuario.dto.CreateEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.dto.ResponseEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import com.casilleros.reserva_casilleros.zona.ZonaRepository;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;

/** Usa la base configurada; @Transactional deshace los datos de cada prueba. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AlquilerTests {

    @Autowired private MockMvc mvc;
    @Autowired private AlquilerService alquilerService;
    @Autowired private AlquilerRepository alquilerRepository;
    @Autowired private CasilleroRepository casilleroRepository;
    @Autowired private ConfiguracionCobroService configuracionCobroService;
    @Autowired private EstudianteRepository estudianteRepository;
    @Autowired private EstudianteService estudianteService;
    @Autowired private MetodoPagoRepository metodoPagoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ZonaRepository zonaRepository;
    @Autowired private Clock clock;

    private UsuarioAutenticado ana;
    private UsuarioAutenticado beto;
    private UsuarioAutenticado admin;
    private Long idAna;
    private Long casillero;
    private Long otroCasillero;
    private MetodoPagoEntity qr;
    private MetodoPagoEntity fisico;
    private BigDecimal totalInicial;

    @BeforeEach
    void preparar() {
        ResponseEstudianteDTO a = registrar("ana");
        idAna = a.getIdEstudiante();
        ana = new UsuarioAutenticado(a.getIdUsuario(), NombreRol.ESTUDIANTE);
        beto = new UsuarioAutenticado(registrar("beto").getIdUsuario(), NombreRol.ESTUDIANTE);
        admin = new UsuarioAutenticado(usuarioRepository.findByCorreo("admin@gmail.com").orElseThrow().getIdUsuario(), NombreRol.ADMIN);
        ZonaEntity zona = zonaRepository.save(ZonaEntity.builder()
                .nombre("Zona de prueba").precioMensual(new BigDecimal("33.50")).build());
        casillero = casilleroRepository.save(CasilleroEntity.builder().numero(900001).zona(zona).build()).getIdCasillero();
        otroCasillero = casilleroRepository.save(CasilleroEntity.builder().numero(900002).zona(zona).build()).getIdCasillero();
        qr = metodoPagoRepository.save(MetodoPagoEntity.builder().nombre("QR prueba").build());
        fisico = metodoPagoRepository.save(MetodoPagoEntity.builder()
                .nombre("Fisico prueba").requiereConfirmacion(true).generaReserva(true).build());
        totalInicial = new BigDecimal("33.50").add(configuracionCobroService.vigente().getPrecioCandado());
    }

    private ResponseEstudianteDTO registrar(String nombre) {
        CreateEstudianteDTO dto = new CreateEstudianteDTO();
        dto.setNombres(nombre);
        dto.setPaterno("Prueba");
        dto.setMaterno("Prueba");
        dto.setCorreo(nombre + ".alquiler@test.local");
        dto.setPassword("secreta1");
        dto.setRegistro("TEST-" + nombre);
        return estudianteService.create(dto);
    }

    private ResponseAlquilerDTO alquilar(UsuarioAutenticado usuario, Long idEstudiante, MetodoPagoEntity metodo, UUID clave) {
        CreateAlquilerDTO dto = new CreateAlquilerDTO();
        dto.setIdCasillero(casillero);
        dto.setIdMetodoPago(metodo.getIdMetodoPago());
        dto.setIdEstudiante(idEstudiante);
        return alquilerService.create(dto, clave, usuario);
    }

    private ResponseAlquilerDTO bloquearYAlquilar(UsuarioAutenticado usuario, MetodoPagoEntity metodo) {
        alquilerService.bloquear(casillero, null, usuario);
        return alquilar(usuario, null, metodo, UUID.randomUUID());
    }

    private EstadoCasillero estado(Long id) {
        return casilleroRepository.findById(id).orElseThrow().getEstado();
    }

    private RequestPostProcessor sesion(UsuarioAutenticado usuario) {
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol().name()))));
    }

    @Test
    void bloqueoInformaElTotalYNoSeReiniciaAlRepetirlo() {
        ResponseBloqueoDTO primero = alquilerService.bloquear(casillero, null, ana);
        assertEquals(0, totalInicial.compareTo(primero.getTotalInicial()));
        assertTrue(primero.getSegundosRestantes() >= 299 && primero.getSegundosRestantes() <= 300);
        assertEquals(primero.getBloqueadoHasta(), alquilerService.bloquear(casillero, null, ana).getBloqueadoHasta());
    }

    @Test
    void casilleroBloqueadoPorOtroNoEstaDisponible() {
        alquilerService.bloquear(casillero, null, ana);
        assertThrows(ConflictoException.class, () -> alquilerService.bloquear(casillero, null, beto));
        assertThrows(ConflictoException.class, () -> alquilar(beto, null, qr, UUID.randomUUID()));
    }

    @Test
    void elegirOtroCasilleroSueltaElAnterior() {
        alquilerService.bloquear(casillero, null, ana);
        alquilerService.bloquear(otroCasillero, null, ana);
        assertEquals(EstadoCasillero.LIBRE, estado(casillero));
        assertEquals(EstadoCasillero.BLOQUEADO, estado(otroCasillero));
    }

    @Test
    void bloqueoVencidoNoPermitePagarYOtroPuedeTomarlo() {
        alquilerService.bloquear(casillero, null, ana);
        casilleroRepository.findById(casillero).orElseThrow().setBloqueadoHasta(LocalDateTime.now(clock).minusSeconds(1));
        assertThrows(ConflictoException.class, () -> alquilar(ana, null, qr, UUID.randomUUID()));
        assertNotNull(alquilerService.bloquear(casillero, null, beto));
    }

    @Test
    void pagoQrOcupaElCasilleroYGeneraCodigoDeRecojo() {
        ResponseAlquilerDTO alquiler = bloquearYAlquilar(ana, qr);
        assertEquals(EstadoAlquiler.ACTIVO, alquiler.getEstado());
        assertEquals(LocalDate.now(clock), alquiler.getFechaInicio());
        assertFalse(alquiler.isCandadoEntregado());
        assertEquals(EstadoPago.CONFIRMADO, alquiler.getPagoInicial().getEstado());
        assertEquals(0, totalInicial.compareTo(alquiler.getPagoInicial().getMonto()));
        assertEquals(1, alquiler.getPagoInicial().getCodigos().size());
        assertEquals(TipoCodigo.RECOJO, alquiler.getPagoInicial().getCodigos().get(0).getTipo());
        assertEquals(EstadoCasillero.OCUPADO, estado(casillero));
    }

    @Test
    void pagoFisicoReservaDosDiasHabilesYGeneraCodigoDePago() {
        ResponseAlquilerDTO alquiler = bloquearYAlquilar(ana, fisico);
        assertEquals(EstadoAlquiler.RESERVADO, alquiler.getEstado());
        assertNull(alquiler.getFechaInicio());
        assertEquals(DiasHabiles.vencimientoPagoFisico(LocalDate.now(clock)), alquiler.getVenceReserva());
        assertEquals(EstadoPago.PENDIENTE, alquiler.getPagoInicial().getEstado());
        assertEquals(TipoCodigo.PAGO, alquiler.getPagoInicial().getCodigos().get(0).getTipo());
        assertEquals(EstadoCasillero.RESERVADO, estado(casillero));
    }

    @Test
    void adminAlquilaEnCajaYEntregaElCandado() {
        assertThrows(SolicitudInvalidaException.class, () -> alquilerService.bloquear(casillero, null, admin));
        alquilerService.bloquear(casillero, idAna, admin);
        ResponseAlquilerDTO alquiler = alquilar(admin, idAna, fisico, UUID.randomUUID());
        assertEquals(EstadoAlquiler.ACTIVO, alquiler.getEstado());
        assertTrue(alquiler.isCandadoEntregado());
        assertEquals(EstadoPago.CONFIRMADO, alquiler.getPagoInicial().getEstado());
        assertTrue(alquiler.getPagoInicial().getCodigos().isEmpty());
        assertEquals(idAna, alquiler.getIdEstudiante());
    }

    @Test
    void repetirLaClaveDevuelveElMismoAlquiler() {
        alquilerService.bloquear(casillero, null, ana);
        UUID clave = UUID.randomUUID();
        ResponseAlquilerDTO primero = alquilar(ana, null, qr, clave);
        assertEquals(primero, alquilar(ana, null, qr, clave));
        assertThrows(ConflictoException.class, () -> alquilar(beto, null, qr, clave));
    }

    @Test
    void estudianteConAlquilerNoPuedeTomarOtro() {
        bloquearYAlquilar(ana, fisico);
        assertThrows(ConflictoException.class, () -> alquilerService.bloquear(otroCasillero, null, ana));
    }

    @Test
    void estudianteConDeudaDeUnAlquilerTerminadoNoPuedeAlquilar() {
        AlquilerEntity terminado = AlquilerEntity.builder()
                .estudiante(estudianteRepository.findById(idAna).orElseThrow())
                .casillero(casilleroRepository.findById(otroCasillero).orElseThrow())
                .estado(EstadoAlquiler.FINALIZADO).build();
        LocalDate periodo = LocalDate.now(clock).minusMonths(2);
        terminado.getCuotas().add(CuotaEntity.builder().alquiler(terminado).tipo(TipoCuota.MENSUALIDAD)
                .periodo(periodo).fechaVencimiento(periodo.plusDays(5)).monto(new BigDecimal("33.50")).build());
        alquilerRepository.save(terminado);
        assertThrows(ConflictoException.class, () -> alquilerService.bloquear(casillero, null, ana));
    }

    @Test
    void metodoInactivoSeRechaza() {
        qr.setActivo(false);
        metodoPagoRepository.saveAndFlush(qr);
        alquilerService.bloquear(casillero, null, ana);
        assertThrows(ConflictoException.class, () -> alquilar(ana, null, qr, UUID.randomUUID()));
    }

    @Test
    void cadaEstudianteVeSoloSuAlquiler() {
        Long id = bloquearYAlquilar(ana, qr).getIdAlquiler();
        assertEquals(id, alquilerService.findMio(ana).getIdAlquiler());
        assertEquals(id, alquilerService.findById(id, admin).getIdAlquiler());
        assertThrows(AccessDeniedException.class, () -> alquilerService.findById(id, beto));
        assertThrows(AccessDeniedException.class, () -> alquilerService.bloquear(otroCasillero, idAna, beto));
    }

    @Test
    void flujoPorHttpYPermisos() throws Exception {
        mvc.perform(post("/api/casillero/" + casillero + "/bloqueo").with(sesion(ana)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.numero").value(900001));
        String json = "{\"idCasillero\":%d,\"idMetodoPago\":%d}".formatted(casillero, qr.getIdMetodoPago());
        var solicitud = post("/api/alquiler").with(sesion(ana)).contentType(MediaType.APPLICATION_JSON).content(json);
        mvc.perform(solicitud).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Falta la cabecera Idempotency-Key"));
        mvc.perform(post("/api/alquiler").with(sesion(ana)).contentType(MediaType.APPLICATION_JSON).content(json)
                        .header("Idempotency-Key", UUID.randomUUID()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pagoInicial.codigos[0].valor").isNotEmpty());
        mvc.perform(get("/api/alquiler/mio").with(sesion(ana))).andExpect(status().isOk());
        mvc.perform(get("/api/alquiler/mio").with(sesion(beto))).andExpect(status().isNotFound());
        mvc.perform(get("/api/alquiler").with(sesion(ana))).andExpect(status().isForbidden());
        mvc.perform(get("/api/alquiler").with(sesion(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/registroauditoria").with(sesion(ana))).andExpect(status().isForbidden());
        mvc.perform(get("/api/registroauditoria").with(sesion(admin))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accion").value("PAGO_REGISTRADO"))
                .andExpect(jsonPath("$[0].usuario").value("ana.alquiler@test.local"));
        assertNotEquals(EstadoCasillero.LIBRE, estado(casillero));
    }
}
