package com.casilleros.reserva_casilleros.cajablanca;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.casilleros.reserva_casilleros.alquiler.AlquilerRepository;
import com.casilleros.reserva_casilleros.alquiler.CuotaRepository;
import com.casilleros.reserva_casilleros.alquiler.Deuda;
import com.casilleros.reserva_casilleros.alquiler.DeudaService;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.common.SolicitudInvalidaException;
import com.casilleros.reserva_casilleros.configuracioncobro.ConfiguracionCobroService;
import com.casilleros.reserva_casilleros.configuracioncobro.entities.ConfiguracionCobroEntity;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.pago.CodigoVerificacionRepository;
import com.casilleros.reserva_casilleros.pago.CodigoVerificacionService;
import com.casilleros.reserva_casilleros.pago.DetallePagoRepository;
import com.casilleros.reserva_casilleros.pago.PagoRepository;
import com.casilleros.reserva_casilleros.pago.PagoService;
import com.casilleros.reserva_casilleros.pago.dto.CreatePagoDTO;
import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import com.casilleros.reserva_casilleros.pago.entities.CodigoVerificacionEntity;
import com.casilleros.reserva_casilleros.pago.entities.DetallePagoEntity;
import com.casilleros.reserva_casilleros.pago.entities.PagoEntity;
import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;
import com.casilleros.reserva_casilleros.pago.enums.TipoCodigo;
import com.casilleros.reserva_casilleros.pago.mapper.PagoMapperImpl;
import com.casilleros.reserva_casilleros.registroauditoria.RegistroAuditoriaService;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.EstudianteService;
import com.casilleros.reserva_casilleros.usuario.UsuarioRepository;
import com.casilleros.reserva_casilleros.usuario.entities.EstudianteEntity;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;

/**
 * Caja blanca: los caminos del documento de McCabe (CP1, CP2...), uno por prueba.
 * Los repositorios se simulan con Mockito, asi que no necesita base de datos.
 */
class CaminoBasicoTests {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 10, 0); // lunes
    private static final LocalDate HOY = AHORA.toLocalDate();
    private static final Clock RELOJ = Clock.fixed(
            AHORA.atZone(ZoneId.of("America/La_Paz")).toInstant(), ZoneId.of("America/La_Paz"));
    private static final UsuarioAutenticado ESTUDIANTE = new UsuarioAutenticado(1L, NombreRol.ESTUDIANTE);
    private static final UsuarioAutenticado ADMIN = new UsuarioAutenticado(2L, NombreRol.ADMIN);
    private static final Deuda SIN_DEUDA = new Deuda(List.of(), BigDecimal.ZERO);

    private final PagoRepository pagos = mock();
    private final AlquilerRepository alquileres = mock();
    private final MetodoPagoRepository metodos = mock();
    private final CodigoVerificacionRepository codigos = mock();
    private final CodigoVerificacionService codigoService = mock();
    private final UsuarioRepository usuarios = mock();

    private static AlquilerEntity alquiler(EstadoAlquiler estado) {
        return AlquilerEntity.builder()
                .idAlquiler(10L)
                .estado(estado)
                .estudiante(EstudianteEntity.builder().idEstudiante(1L).build())
                .casillero(CasilleroEntity.builder().idCasillero(5L).numero(5).estado(EstadoCasillero.RESERVADO).build())
                .build();
    }

    private static CuotaEntity cuota(AlquilerEntity alquiler, TipoCuota tipo, String monto, LocalDate emitida) {
        CuotaEntity cuota = CuotaEntity.builder()
                .idCuota(20L).alquiler(alquiler).tipo(tipo).monto(new BigDecimal(monto)).build();
        cuota.emitir(emitida);
        return cuota;
    }

    private static PagoEntity pago(AlquilerEntity alquiler, EstadoPago estado, String monto, LocalDateTime fecha,
            CuotaEntity cubre) {
        PagoEntity pago = PagoEntity.builder()
                .idPago(30L).alquiler(alquiler).estado(estado).monto(new BigDecimal(monto)).fecha(fecha).build();
        pago.getDetalles().add(DetallePagoEntity.builder()
                .pago(pago).cuota(cubre).montoAplicado(new BigDecimal(monto)).build());
        return pago;
    }

    private static Deuda deudaDe(AlquilerEntity alquiler, String total) {
        CuotaEntity cuota = cuota(alquiler, TipoCuota.MENSUALIDAD, "40.00", HOY.minusDays(6));
        BigDecimal saldo = new BigDecimal(total);
        return new Deuda(List.of(new Deuda.CuotaPendiente(cuota, new BigDecimal("5.00"), BigDecimal.ZERO, saldo)), saldo);
    }

    private PagoService pagoService(DeudaService deudaService) {
        return new PagoService(pagos, alquileres, metodos, codigos, usuarios, codigoService, deudaService,
                mock(EstudianteService.class), mock(RegistroAuditoriaService.class), new PagoMapperImpl(), RELOJ);
    }

    // ---------------------------------------------------------------- Programa 1

    @Nested
    @DisplayName("Programa 1: PagoService.registrar, V(G) = 6")
    class Registrar {

        private static final UUID CLAVE = UUID.fromString("11111111-1111-1111-1111-111111111111");
        private final DeudaService deudaService = mock();

        private ResponsePagoDTO registrar(AlquilerEntity alquiler, String monto) {
            when(alquileres.findParaActualizar(10L)).thenReturn(Optional.of(alquiler));
            CreatePagoDTO dto = new CreatePagoDTO();
            dto.setIdAlquiler(10L);
            dto.setIdMetodoPago(1L);
            dto.setMonto(new BigDecimal(monto));
            return pagoService(deudaService).registrar(dto, CLAVE, ESTUDIANTE);
        }

        private void conMetodoQr(boolean activo) {
            when(metodos.findById(1L)).thenReturn(Optional.of(
                    MetodoPagoEntity.builder().idMetodoPago(1L).nombre("QR").activo(activo).build()));
        }

        @Test
        @DisplayName("CP1 (1-2-3-15): repetir la clave devuelve el mismo pago")
        void cp1() {
            AlquilerEntity alquiler = alquiler(EstadoAlquiler.ACTIVO);
            PagoEntity anterior = pago(alquiler, EstadoPago.CONFIRMADO, "5.00", AHORA,
                    cuota(alquiler, TipoCuota.MENSUALIDAD, "40.00", HOY));
            when(pagos.findByClaveIdempotencia(CLAVE)).thenReturn(Optional.of(anterior));
            when(deudaService.calcular(alquiler, AHORA)).thenReturn(deudaDe(alquiler, "40.00"));

            ResponsePagoDTO respuesta = registrar(alquiler, "5.00");

            assertEquals(30L, respuesta.getIdPago());
            assertEquals(new BigDecimal("40.00"), respuesta.getDeudaRestante());
            verify(pagos, never()).save(any());
        }

        @Test
        @DisplayName("CP2 (1-2-4-5-15): una reserva no admite pagos de mensualidades")
        void cp2() {
            rechaza(ConflictoException.class, "El alquiler no admite pagos de mensualidades",
                    alquiler(EstadoAlquiler.RESERVADO), "10.00");
        }

        @Test
        @DisplayName("CP3 (1-2-4-6-7-8-15): metodo de pago desactivado")
        void cp3() {
            conMetodoQr(false);
            rechaza(ConflictoException.class, "El método de pago no está disponible",
                    alquiler(EstadoAlquiler.ACTIVO), "10.00");
        }

        @Test
        @DisplayName("CP4 (1-2-4-6-7-9-10-11-15): no hay deuda")
        void cp4() {
            AlquilerEntity alquiler = alquiler(EstadoAlquiler.ACTIVO);
            conMetodoQr(true);
            when(deudaService.calcular(alquiler, AHORA)).thenReturn(SIN_DEUDA);
            rechaza(ConflictoException.class, "No hay deuda por pagar", alquiler, "10.00");
        }

        @Test
        @DisplayName("CP5 (1-2-4-6-7-9-10-12-13-15): el monto supera la deuda")
        void cp5() {
            AlquilerEntity alquiler = alquiler(EstadoAlquiler.ACTIVO);
            conMetodoQr(true);
            when(deudaService.calcular(alquiler, AHORA)).thenReturn(deudaDe(alquiler, "45.00"));
            rechaza(SolicitudInvalidaException.class, "El monto supera la deuda de 45.00 Bs", alquiler, "45.01");
        }

        @Test
        @DisplayName("CP6 (1-2-4-6-7-9-10-12-14-15): paga toda la deuda")
        void cp6() {
            pagaTodo(alquiler(EstadoAlquiler.ACTIVO));
        }

        @Test
        @DisplayName("CP7 (condicion compuesta, linea 93): un alquiler terminado tambien puede pagar su deuda")
        void cp7() {
            pagaTodo(alquiler(EstadoAlquiler.FINALIZADO));
        }

        private void pagaTodo(AlquilerEntity alquiler) {
            conMetodoQr(true);
            // Antes de pagar debe 45; despues, nada
            when(deudaService.calcular(alquiler, AHORA)).thenReturn(deudaDe(alquiler, "45.00"), SIN_DEUDA);

            ResponsePagoDTO respuesta = registrar(alquiler, "45.00");

            assertEquals(EstadoPago.CONFIRMADO, respuesta.getEstado());
            assertEquals(new BigDecimal("45.00"), respuesta.getMonto());
            assertEquals(BigDecimal.ZERO, respuesta.getDeudaRestante());
            verify(pagos).save(any());
        }

        private void rechaza(Class<? extends RuntimeException> error, String mensaje, AlquilerEntity alquiler, String monto) {
            assertEquals(mensaje, assertThrows(error, () -> registrar(alquiler, monto)).getMessage());
            verify(pagos, never()).save(any());
        }
    }

    // ---------------------------------------------------------------- Programa 2

    @Nested
    @DisplayName("Programa 2: DeudaService.calcular, V(G) = 4")
    class Calcular {

        private final CuotaRepository cuotas = mock();
        private final DetallePagoRepository detalles = mock();
        private final ConfiguracionCobroService configuracion = mock();

        private Deuda calcular(AlquilerEntity alquiler) {
            return new DeudaService(cuotas, detalles, configuracion).calcular(alquiler, AHORA);
        }

        private void conCuotas(AlquilerEntity alquiler, CuotaEntity... lista) {
            when(configuracion.vigente()).thenReturn(
                    ConfiguracionCobroEntity.builder().montoMora(new BigDecimal("5.00")).build());
            when(cuotas.findByAlquilerOrderByPeriodoAscIdCuotaAsc(alquiler)).thenReturn(List.of(lista));
        }

        @Test
        @DisplayName("CP1 (1-2-3-10): una reserva no genera deuda")
        void cp1() {
            Deuda deuda = calcular(alquiler(EstadoAlquiler.RESERVADO));

            assertTrue(deuda.sinSaldo());
            assertTrue(deuda.cuotas().isEmpty());
            verifyNoInteractions(cuotas, detalles, configuracion);
        }

        @Test
        @DisplayName("CP2 (1-2-4-5-9-10): alquiler activo sin cuotas")
        void cp2() {
            AlquilerEntity alquiler = alquiler(EstadoAlquiler.ACTIVO);
            conCuotas(alquiler);

            assertTrue(calcular(alquiler).sinSaldo());
        }

        @Test
        @DisplayName("CP3 (1-2-4-5-6-7-8-5-9-10): una mensualidad vencida suma su mora")
        void cp3() {
            debe45(alquiler(EstadoAlquiler.ACTIVO));
        }

        @Test
        @DisplayName("CP4 (1-2-4-5-6-7-5-9-10): una cuota pagada no aparece en la deuda")
        void cp4() {
            AlquilerEntity alquiler = alquiler(EstadoAlquiler.ACTIVO);
            CuotaEntity cuota = cuota(alquiler, TipoCuota.MENSUALIDAD, "40.00", HOY);
            conCuotas(alquiler, cuota);
            when(detalles.findByAlquiler(alquiler))
                    .thenReturn(pago(alquiler, EstadoPago.CONFIRMADO, "40.00", AHORA, cuota).getDetalles());

            Deuda deuda = calcular(alquiler);

            assertTrue(deuda.sinSaldo());
            assertTrue(deuda.cuotas().isEmpty());
        }

        @Test
        @DisplayName("CP5 (condicion compuesta, linea 39): un alquiler terminado conserva su deuda")
        void cp5() {
            debe45(alquiler(EstadoAlquiler.FINALIZADO));
        }

        private void debe45(AlquilerEntity alquiler) {
            conCuotas(alquiler, cuota(alquiler, TipoCuota.MENSUALIDAD, "40.00", HOY.minusDays(6)));

            Deuda deuda = calcular(alquiler);

            assertEquals(new BigDecimal("45.00"), deuda.total());
            assertEquals(1, deuda.cuotas().size());
            assertEquals(new BigDecimal("5.00"), deuda.cuotas().getFirst().mora());
        }
    }

    // ---------------------------------------------------------------- Programa 3

    @Nested
    @DisplayName("Programa 3: PagoService.confirmar, V(G) = 4")
    class Confirmar {

        private final DeudaService deudaService = mock();

        private ResponsePagoDTO confirmar(PagoEntity pago) {
            when(pagos.findIdAlquiler(30L)).thenReturn(Optional.of(10L));
            when(alquileres.findParaActualizar(10L)).thenReturn(Optional.of(pago.getAlquiler()));
            when(pagos.findById(30L)).thenReturn(Optional.of(pago));
            return pagoService(deudaService).confirmar(30L, ADMIN);
        }

        private PagoEntity mensualidad(EstadoPago estado, LocalDateTime fecha) {
            AlquilerEntity alquiler = alquiler(EstadoAlquiler.ACTIVO);
            return pago(alquiler, estado, "5.00", fecha, cuota(alquiler, TipoCuota.MENSUALIDAD, "40.00", HOY));
        }

        @Test
        @DisplayName("CP1 (1-2-3-10): el pago ya estaba confirmado")
        void cp1() {
            PagoEntity pago = mensualidad(EstadoPago.CONFIRMADO, AHORA);

            assertEquals("El pago no está pendiente",
                    assertThrows(ConflictoException.class, () -> confirmar(pago)).getMessage());
        }

        @Test
        @DisplayName("CP2 (1-2-4-5-10): el pago vencio")
        void cp2() {
            PagoEntity pago = mensualidad(EstadoPago.PENDIENTE, AHORA.minusDays(7));

            assertEquals("El pago venció. El estudiante debe generar otro",
                    assertThrows(ConflictoException.class, () -> confirmar(pago)).getMessage());
            assertEquals(EstadoPago.PENDIENTE, pago.getEstado());
        }

        @Test
        @DisplayName("CP3 (1-2-4-6-7-8-9-10): confirmar el pago inicial empieza el alquiler")
        void cp3() {
            AlquilerEntity alquiler = alquiler(EstadoAlquiler.RESERVADO);
            alquiler.setVenceReserva(AHORA.plusDays(2));
            PagoEntity pago = pago(alquiler, EstadoPago.PENDIENTE, "20.00", AHORA,
                    cuota(alquiler, TipoCuota.CANDADO, "20.00", HOY));
            when(deudaService.calcular(alquiler, AHORA)).thenReturn(SIN_DEUDA);

            ResponsePagoDTO respuesta = confirmar(pago);

            assertEquals(EstadoPago.CONFIRMADO, respuesta.getEstado());
            assertEquals(EstadoAlquiler.ACTIVO, alquiler.getEstado());
            assertEquals(HOY, alquiler.getFechaInicio());
            assertNull(alquiler.getVenceReserva());
            assertEquals(EstadoCasillero.OCUPADO, alquiler.getCasillero().getEstado());
            verify(codigoService).generar(pago, TipoCodigo.RECOJO);
        }

        @Test
        @DisplayName("CP4 (1-2-4-6-7-9-10): confirmar una mensualidad solo baja la deuda")
        void cp4() {
            PagoEntity pago = mensualidad(EstadoPago.PENDIENTE, AHORA);
            CodigoVerificacionEntity codigo = CodigoVerificacionEntity.builder().pago(pago).tipo(TipoCodigo.PAGO).build();
            when(codigos.findByPagoAndTipo(pago, TipoCodigo.PAGO)).thenReturn(Optional.of(codigo));
            when(deudaService.calcular(pago.getAlquiler(), AHORA)).thenReturn(deudaDe(pago.getAlquiler(), "35.00"));

            ResponsePagoDTO respuesta = confirmar(pago);

            assertEquals(EstadoPago.CONFIRMADO, respuesta.getEstado());
            assertEquals(new BigDecimal("35.00"), respuesta.getDeudaRestante());
            assertTrue(codigo.isUsado());
            verify(codigoService, never()).generar(any(), any());
        }
    }
}
