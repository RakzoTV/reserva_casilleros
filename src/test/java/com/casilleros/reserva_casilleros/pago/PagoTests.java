package com.casilleros.reserva_casilleros.pago;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

import com.casilleros.reserva_casilleros.alquiler.AlquilerRepository;
import com.casilleros.reserva_casilleros.alquiler.AlquilerService;
import com.casilleros.reserva_casilleros.alquiler.CuotaRepository;
import com.casilleros.reserva_casilleros.alquiler.dto.CreateAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseDeudaDTO;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.common.SolicitudInvalidaException;
import com.casilleros.reserva_casilleros.configuracioncobro.ConfiguracionCobroService;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.pago.dto.CreatePagoDTO;
import com.casilleros.reserva_casilleros.pago.dto.ResponseCodigoDTO;
import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;
import com.casilleros.reserva_casilleros.pago.enums.TipoCodigo;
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
class PagoTests {

    @Autowired private MockMvc mvc;
    @Autowired private AlquilerService alquilerService;
    @Autowired private AlquilerRepository alquilerRepository;
    @Autowired private CasilleroRepository casilleroRepository;
    @Autowired private ConfiguracionCobroService configuracionCobroService;
    @Autowired private CuotaRepository cuotaRepository;
    @Autowired private EstudianteService estudianteService;
    @Autowired private MetodoPagoRepository metodoPagoRepository;
    @Autowired private PagoRepository pagoRepository;
    @Autowired private PagoService pagoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ZonaRepository zonaRepository;
    @Autowired private Clock clock;

    private UsuarioAutenticado ana;
    private UsuarioAutenticado beto;
    private UsuarioAutenticado admin;
    private Long casillero;
    private MetodoPagoEntity qr;
    private MetodoPagoEntity fisico;
    private LocalDate hoy;

    @BeforeEach
    void preparar() {
        hoy = LocalDate.now(clock);
        ana = registrar("ana");
        beto = registrar("beto");
        admin = new UsuarioAutenticado(usuarioRepository.findByCorreo("admin@gmail.com").orElseThrow().getIdUsuario(), NombreRol.ADMIN);
        configuracionCobroService.vigente().setMontoMora(new BigDecimal("5.00"));
        ZonaEntity zona = zonaRepository.save(ZonaEntity.builder()
                .nombre("Zona de prueba").precioMensual(new BigDecimal("30.00")).build());
        casillero = casilleroRepository.save(CasilleroEntity.builder().numero(900001).zona(zona).build()).getIdCasillero();
        qr = metodoPagoRepository.save(MetodoPagoEntity.builder().nombre("QR prueba").build());
        fisico = metodoPagoRepository.save(MetodoPagoEntity.builder()
                .nombre("Fisico prueba").requiereConfirmacion(true).generaReserva(true).build());
    }

    private UsuarioAutenticado registrar(String nombre) {
        CreateEstudianteDTO dto = new CreateEstudianteDTO();
        dto.setNombres(nombre);
        dto.setPaterno("Prueba");
        dto.setMaterno("Prueba");
        dto.setCorreo(nombre + ".pago@test.local");
        dto.setPassword("secreta1");
        dto.setRegistro("TEST-" + nombre);
        return new UsuarioAutenticado(estudianteService.create(dto).getIdUsuario(), NombreRol.ESTUDIANTE);
    }

    private ResponseAlquilerDTO alquilar(MetodoPagoEntity metodo) {
        alquilerService.bloquear(casillero, null, ana);
        CreateAlquilerDTO dto = new CreateAlquilerDTO();
        dto.setIdCasillero(casillero);
        dto.setIdMetodoPago(metodo.getIdMetodoPago());
        return alquilerService.create(dto, UUID.randomUUID(), ana);
    }

    /** Agrega una mensualidad de 30 Bs cuyo plazo sin mora termina en la fecha indicada. */
    private void cuotaQueVence(Long idAlquiler, LocalDate vencimiento) {
        cuotaRepository.save(CuotaEntity.builder()
                .alquiler(alquiler(idAlquiler)).tipo(TipoCuota.MENSUALIDAD)
                .periodo(vencimiento.minusDays(5)).fechaVencimiento(vencimiento)
                .monto(new BigDecimal("30.00")).build());
    }

    private AlquilerEntity alquiler(Long id) {
        return alquilerRepository.findById(id).orElseThrow();
    }

    private ResponsePagoDTO pagar(UsuarioAutenticado usuario, Long idAlquiler, MetodoPagoEntity metodo, String monto, UUID clave) {
        CreatePagoDTO dto = new CreatePagoDTO();
        dto.setIdAlquiler(idAlquiler);
        dto.setIdMetodoPago(metodo.getIdMetodoPago());
        dto.setMonto(new BigDecimal(monto));
        return pagoService.registrar(dto, clave, usuario);
    }

    private ResponsePagoDTO pagar(Long idAlquiler, MetodoPagoEntity metodo, String monto) {
        return pagar(ana, idAlquiler, metodo, monto, UUID.randomUUID());
    }

    private ResponseDeudaDTO deuda(Long idAlquiler) {
        return alquilerService.findDeuda(idAlquiler, ana);
    }

    private static void assertMonto(String esperado, BigDecimal real) {
        assertEquals(0, new BigDecimal(esperado).compareTo(real), "esperado " + esperado + ", real " + real);
    }

    private static String codigo(ResponsePagoDTO pago, TipoCodigo tipo) {
        return pago.getCodigos().stream().filter(c -> c.getTipo() == tipo).map(ResponseCodigoDTO::getValor)
                .findFirst().orElseThrow();
    }

    private void fechar(Long idPago, LocalDateTime fecha) {
        pagoRepository.findById(idPago).orElseThrow().setFecha(fecha);
        pagoRepository.flush();
    }

    // ---------------------------------------------------------------- deuda y mora

    @Test
    void alquilerRecienPagadoNoTieneDeuda() {
        assertMonto("0", deuda(alquilar(qr).getIdAlquiler()).getTotal());
    }

    @Test
    void reservaNoGeneraDeudaNiAdmiteMensualidades() {
        Long id = alquilar(fisico).getIdAlquiler();
        assertMonto("0", deuda(id).getTotal());
        assertThrows(ConflictoException.class, () -> pagar(id, qr, "10"));
    }

    @Test
    void moraEmpiezaElDiaSiguienteAlPlazo() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy);
        assertMonto("30", deuda(id).getTotal());
        cuotaQueVence(id, hoy.minusDays(1));
        ResponseDeudaDTO deuda = deuda(id);
        assertMonto("65", deuda.getTotal());
        assertMonto("5", deuda.getTotalMora());
        assertEquals(2, deuda.getMesesAdeudados());
        assertEquals(hoy.minusDays(1), deuda.getCuotas().get(0).getFechaVencimiento());
    }

    @Test
    void cambiarLaTarifaNoAlteraLaMoraYaAplicada() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy.minusDays(1));
        assertMonto("25", pagar(id, qr, "10").getDeudaRestante());
        configuracionCobroService.vigente().setMontoMora(new BigDecimal("50.00"));
        assertMonto("25", deuda(id).getTotal());
    }

    @Test
    void cuotaPagadaAntesDeVencerNoGeneraMoraDespues() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy);
        pagar(id, qr, "30");
        CuotaEntity cuota = cuotaRepository.findByAlquilerOrderByPeriodoAscIdCuotaAsc(alquiler(id)).get(0);
        cuota.setFechaVencimiento(hoy.minusDays(1));
        assertMonto("0", deuda(id).getTotal());
    }

    // ---------------------------------------------------------------- registro de pago

    @Test
    void pagoParcialCubrePrimeroLaCuotaMasAntigua() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy.minusDays(31));
        cuotaQueVence(id, hoy.minusDays(1));
        ResponsePagoDTO pago = pagar(id, qr, "40.50");
        assertEquals(EstadoPago.CONFIRMADO, pago.getEstado());
        assertMonto("29.50", pago.getDeudaRestante());
        ResponseDeudaDTO deuda = deuda(id);
        assertEquals(1, deuda.getCuotas().size());
        assertMonto("5.50", deuda.getCuotas().get(0).getPagado());
        assertMonto("0", pagar(id, qr, "29.50").getDeudaRestante());
    }

    @Test
    void rechazaPagarDeMasOSinDeuda() {
        Long id = alquilar(qr).getIdAlquiler();
        assertThrows(ConflictoException.class, () -> pagar(id, qr, "30"));
        cuotaQueVence(id, hoy);
        assertThrows(SolicitudInvalidaException.class, () -> pagar(id, qr, "30.01"));
        assertMonto("0", pagar(id, qr, "30").getDeudaRestante());
    }

    @Test
    void repetirLaClaveNoDuplicaElPago() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy);
        UUID clave = UUID.randomUUID();
        ResponsePagoDTO primero = pagar(ana, id, qr, "10", clave);
        assertEquals(primero.getIdPago(), pagar(ana, id, qr, "10", clave).getIdPago());
        assertMonto("20", deuda(id).getTotal());
        assertThrows(ConflictoException.class, () -> pagar(ana, id, qr, "15", clave));
    }

    @Test
    void nadiePagaNiVeLaDeudaDeOtro() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy);
        assertThrows(AccessDeniedException.class, () -> pagar(beto, id, qr, "10", UUID.randomUUID()));
        assertThrows(AccessDeniedException.class, () -> alquilerService.findDeuda(id, beto));
    }

    @Test
    void adminCobraEnCajaYQuedaConfirmado() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy);
        ResponsePagoDTO pago = pagar(admin, id, fisico, "30", UUID.randomUUID());
        assertEquals(EstadoPago.CONFIRMADO, pago.getEstado());
        assertTrue(pago.getCodigos().isEmpty());
    }

    // ---------------------------------------------------------------- pago fisico

    @Test
    void mensualidadFisicaNoReduceLaDeudaHastaConfirmarla() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy);
        ResponsePagoDTO pago = pagar(id, fisico, "30");
        assertEquals(EstadoPago.PENDIENTE, pago.getEstado());
        assertNotNull(pago.getLimitePendiente());
        assertMonto("30", pago.getDeudaRestante());
        assertThrows(ConflictoException.class, () -> pagar(id, qr, "30"));

        Long encontrado = pagoService.findByCodigo(" " + codigo(pago, TipoCodigo.PAGO).toLowerCase()).getIdPago();
        ResponsePagoDTO confirmado = pagoService.confirmar(encontrado, admin);
        assertEquals(EstadoPago.CONFIRMADO, confirmado.getEstado());
        assertMonto("0", confirmado.getDeudaRestante());
        assertTrue(confirmado.getCodigos().get(0).isUsado());
        assertThrows(ConflictoException.class, () -> pagoService.confirmar(encontrado, admin));
    }

    @Test
    void pagoFisicoGeneradoEnPlazoNoTieneMoraSiSePagaATiempo() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy.minusDays(1));
        Long idPago = pagoFisicoEnPlazo(id);
        assertMonto("30", deuda(id).getTotal());
        assertMonto("0", pagoService.confirmar(idPago, admin).getDeudaRestante());
    }

    @Test
    void pagoFisicoVencidoNoSeConfirmaYLaMoraSeAplica() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy.minusDays(10));
        Long idPago = pagoFisicoEnPlazo(id);
        fechar(idPago, hoy.minusDays(10).atTime(9, 0));
        assertMonto("35", deuda(id).getTotal());
        assertThrows(ConflictoException.class, () -> pagoService.confirmar(idPago, admin));
        // Al generar otro pago, el vencido se anula solo
        assertMonto("0", pagar(id, qr, "35").getDeudaRestante());
        assertEquals(EstadoPago.ANULADO, pagoRepository.findById(idPago).orElseThrow().getEstado());
    }

    /** Genera el pago fisico con la cuota aun en plazo y luego lo fecha el dia en que esta vencia (o ayer). */
    private Long pagoFisicoEnPlazo(Long idAlquiler) {
        CuotaEntity cuota = cuotaRepository.findByAlquilerOrderByPeriodoAscIdCuotaAsc(alquiler(idAlquiler)).get(0);
        LocalDate vencimiento = cuota.getFechaVencimiento();
        cuota.setFechaVencimiento(hoy);
        Long idPago = pagar(idAlquiler, fisico, "30").getIdPago();
        cuota.setFechaVencimiento(vencimiento);
        fechar(idPago, vencimiento.atTime(9, 0));
        return idPago;
    }

    @Test
    void confirmarElPagoInicialActivaElAlquilerYPermiteRecogerElCandado() {
        ResponseAlquilerDTO reserva = alquilar(fisico);
        Long id = reserva.getIdAlquiler();
        String codigoPago = codigo(reserva.getPagoInicial(), TipoCodigo.PAGO);
        assertThrows(ConflictoException.class, () -> pagoService.entregarCandado(codigoPago, admin));

        ResponsePagoDTO pago = pagoService.confirmar(reserva.getPagoInicial().getIdPago(), admin);
        assertEquals(EstadoAlquiler.ACTIVO, alquiler(id).getEstado());
        assertEquals(hoy, alquiler(id).getFechaInicio());
        assertEquals(EstadoCasillero.OCUPADO, casilleroRepository.findById(casillero).orElseThrow().getEstado());

        String recojo = codigo(pago, TipoCodigo.RECOJO);
        pagoService.entregarCandado(recojo, admin);
        assertTrue(alquiler(id).isCandadoEntregado());
        assertThrows(ConflictoException.class, () -> pagoService.entregarCandado(recojo, admin));
    }

    // ---------------------------------------------------------------- anulacion

    @Test
    void anularMensualidadDevuelveLaDeudaYRecalculaLaMora() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy);
        Long idPago = pagar(id, qr, "30").getIdPago();
        cuotaRepository.findByAlquilerOrderByPeriodoAscIdCuotaAsc(alquiler(id)).get(0).setFechaVencimiento(hoy.minusDays(1));
        assertMonto("0", deuda(id).getTotal());
        ResponsePagoDTO anulado = pagoService.anular(idPago, "Cobro duplicado", admin);
        assertEquals(EstadoPago.ANULADO, anulado.getEstado());
        assertMonto("35", anulado.getDeudaRestante());
        assertThrows(ConflictoException.class, () -> pagoService.anular(idPago, "Otra vez", admin));
    }

    @Test
    void anularPagoInicialCancelaElAlquilerYLiberaElCasillero() {
        ResponseAlquilerDTO alquiler = alquilar(qr);
        Long id = alquiler.getIdAlquiler();
        cuotaQueVence(id, hoy);
        Long mensualidad = pagar(id, qr, "30").getIdPago();
        String recojo = codigo(alquiler.getPagoInicial(), TipoCodigo.RECOJO);

        pagoService.anular(alquiler.getPagoInicial().getIdPago(), "Se arrepintió", admin);
        assertEquals(EstadoAlquiler.CANCELADO, alquiler(id).getEstado());
        assertEquals(EstadoCasillero.LIBRE, casilleroRepository.findById(casillero).orElseThrow().getEstado());
        assertEquals(EstadoPago.ANULADO, pagoRepository.findById(mensualidad).orElseThrow().getEstado());
        assertMonto("0", deuda(id).getTotal());
        assertThrows(ConflictoException.class, () -> pagoService.entregarCandado(recojo, admin));
        assertNotNull(alquilerService.bloquear(casillero, null, ana));
    }

    @Test
    void conElCandadoEntregadoNoSeAnulaElPagoInicial() {
        ResponseAlquilerDTO alquiler = alquilar(qr);
        pagoService.entregarCandado(codigo(alquiler.getPagoInicial(), TipoCodigo.RECOJO), admin);
        assertThrows(ConflictoException.class,
                () -> pagoService.anular(alquiler.getPagoInicial().getIdPago(), "Motivo", admin));
        assertFalse(alquiler(alquiler.getIdAlquiler()).getEstado() == EstadoAlquiler.CANCELADO);
    }

    // ---------------------------------------------------------------- historial, deuda de un alquiler terminado y HTTP

    @Test
    void historialMuestraSoloLosPagosPropios() {
        alquilar(qr);
        assertEquals(1, pagoService.findAll(null, ana).size());
        assertEquals(0, pagoService.findAll(null, beto).size());
        Long idAna = pagoService.findAll(null, ana).get(0).getIdEstudiante();
        assertEquals(1, pagoService.findAll(idAna, admin).size());
        assertThrows(AccessDeniedException.class, () -> pagoService.findAll(idAna, beto));
    }

    @Test
    void deudaDeUnAlquilerTerminadoSePuedePagar() {
        Long id = alquilar(qr).getIdAlquiler();
        cuotaQueVence(id, hoy);
        alquiler(id).setEstado(EstadoAlquiler.FINALIZADO);
        casilleroRepository.findById(casillero).orElseThrow().asignar(EstadoCasillero.LIBRE);
        assertEquals(id, alquilerService.findMio(ana).getIdAlquiler());
        assertThrows(ConflictoException.class, () -> alquilerService.bloquear(casillero, null, ana));
        pagar(id, qr, "30");
        assertNotNull(alquilerService.bloquear(casillero, null, ana));
    }

    private RequestPostProcessor sesion(UsuarioAutenticado usuario) {
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol().name()))));
    }

    @Test
    void validacionesYPermisosPorHttp() throws Exception {
        ResponseAlquilerDTO alquiler = alquilar(qr);
        Long id = alquiler.getIdAlquiler();
        Long idPago = alquiler.getPagoInicial().getIdPago();
        cuotaQueVence(id, hoy);
        for (String monto : List.of("0", "-5", "10.555", "null")) {
            mvc.perform(post("/api/pago").with(sesion(ana)).header("Idempotency-Key", UUID.randomUUID())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"idAlquiler\":" + id + ",\"idMetodoPago\":" + qr.getIdMetodoPago() + ",\"monto\":" + monto + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.monto").exists());
        }
        mvc.perform(get("/api/alquiler/" + id + "/deuda").with(sesion(ana))).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(30));
        mvc.perform(get("/api/alquiler/" + id + "/deuda").with(sesion(beto))).andExpect(status().isForbidden());
        mvc.perform(get("/api/pago").with(sesion(ana))).andExpect(status().isOk());

        String recojo = codigo(alquiler.getPagoInicial(), TipoCodigo.RECOJO);
        String motivo = "{\"motivo\":\"Prueba\"}";
        mvc.perform(get("/api/codigo/" + recojo).with(sesion(ana))).andExpect(status().isForbidden());
        mvc.perform(post("/api/codigo/" + recojo + "/entrega").with(sesion(ana))).andExpect(status().isForbidden());
        mvc.perform(post("/api/pago/" + idPago + "/confirmacion").with(sesion(ana))).andExpect(status().isForbidden());
        mvc.perform(post("/api/pago/" + idPago + "/anulacion").with(sesion(ana))
                .contentType(MediaType.APPLICATION_JSON).content(motivo)).andExpect(status().isForbidden());
        mvc.perform(post("/api/pago/" + idPago + "/anulacion").with(sesion(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/codigo/NOEXISTE").with(sesion(admin))).andExpect(status().isNotFound());
        mvc.perform(post("/api/pago/" + idPago + "/anulacion").with(sesion(admin))
                .contentType(MediaType.APPLICATION_JSON).content(motivo)).andExpect(status().isOk());
    }
}
