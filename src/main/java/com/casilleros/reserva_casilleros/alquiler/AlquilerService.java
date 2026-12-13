package com.casilleros.reserva_casilleros.alquiler;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.alquiler.dto.CreateAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseDeudaDTO;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import com.casilleros.reserva_casilleros.alquiler.mapper.AlquilerMapper;
import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.dto.ResponseBloqueoDTO;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.common.DiasHabiles;
import com.casilleros.reserva_casilleros.configuracioncobro.ConfiguracionCobroService;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.pago.PagoRepository;
import com.casilleros.reserva_casilleros.pago.PagoService;
import com.casilleros.reserva_casilleros.pago.entities.PagoEntity;
import com.casilleros.reserva_casilleros.registroauditoria.RegistroAuditoriaService;
import com.casilleros.reserva_casilleros.registroauditoria.enums.AccionAuditoria;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.EstudianteService;
import com.casilleros.reserva_casilleros.usuario.entities.EstudianteEntity;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AlquilerService {

    private static final Duration DURACION_BLOQUEO = Duration.ofMinutes(5);
    private static final int CUOTAS_PARA_LIBERAR = 2;
    private static final List<EstadoAlquiler> VIGENTES = List.of(EstadoAlquiler.RESERVADO, EstadoAlquiler.ACTIVO);

    private final AlquilerRepository alquilerRepository;
    private final CasilleroRepository casilleroRepository;
    private final MetodoPagoRepository metodoPagoRepository;
    private final PagoRepository pagoRepository;
    private final EstudianteService estudianteService;
    private final ConfiguracionCobroService configuracionCobroService;
    private final PagoService pagoService;
    private final DeudaService deudaService;
    private final CuotaService cuotaService;
    private final RegistroAuditoriaService registroAuditoriaService;
    private final AlquilerMapper alquilerMapper;
    private final Clock clock;

    /** CU-04, primer paso: aparta el casillero 5 minutos para pagar (RN-05). */
    @Transactional
    public ResponseBloqueoDTO bloquear(Long idCasillero, Long idEstudiante, UsuarioAutenticado usuario) {
        EstudianteEntity estudiante = estudianteService.resolver(usuario, idEstudiante);
        validarPuedeAlquilar(estudiante);

        LocalDateTime ahora = LocalDateTime.now(clock);
        // Si el elegido no esta disponible, la transaccion se deshace y conserva su bloqueo anterior
        casilleroRepository.soltarOtrosBloqueos(estudiante, idCasillero);
        boolean obtenido = casilleroRepository.bloquear(idCasillero, estudiante, ahora.plus(DURACION_BLOQUEO), ahora) == 1;

        CasilleroEntity casillero = casilleroRepository.findById(idCasillero)
                .orElseThrow(() -> new EntityNotFoundException("Casillero no encontrado"));
        // Volver a elegir el mismo casillero no reinicia los 5 minutos
        if (!obtenido && !casillero.bloqueadoVigentePara(estudiante, ahora)) {
            throw new ConflictoException("El casillero no está disponible");
        }

        BigDecimal precioMensual = casillero.getZona().getPrecioMensual();
        BigDecimal precioCandado = configuracionCobroService.vigente().getPrecioCandado();
        return ResponseBloqueoDTO.builder()
                .idCasillero(casillero.getIdCasillero())
                .numero(casillero.getNumero())
                .bloqueadoHasta(casillero.getBloqueadoHasta())
                .segundosRestantes(Duration.between(ahora, casillero.getBloqueadoHasta()).toSeconds())
                .precioMensual(precioMensual)
                .precioCandado(precioCandado)
                .totalInicial(precioMensual.add(precioCandado))
                .build();
    }

    /** CU-04, segundo paso: crea el alquiler con su pago inicial. Repetir la clave devuelve el mismo alquiler. */
    @Transactional
    public ResponseAlquilerDTO create(CreateAlquilerDTO dto, UUID clave, UsuarioAutenticado usuario) {
        EstudianteEntity estudiante = estudianteService.resolver(usuario, dto.getIdEstudiante());
        // Primero se bloquea la fila: asi un reintento simultaneo espera y encuentra el pago ya registrado
        CasilleroEntity casillero = casilleroRepository.findParaActualizar(dto.getIdCasillero())
                .orElseThrow(() -> new EntityNotFoundException("Casillero no encontrado"));

        PagoEntity anterior = pagoRepository.findByClaveIdempotencia(clave).orElse(null);
        if (anterior != null) {
            return repetido(anterior, estudiante, casillero);
        }

        LocalDateTime ahora = LocalDateTime.now(clock);
        if (!casillero.bloqueadoVigentePara(estudiante, ahora)) {
            throw new ConflictoException("El tiempo para pagar venció. Elige el casillero otra vez");
        }
        validarPuedeAlquilar(estudiante);
        MetodoPagoEntity metodo = metodoPagoRepository.findById(dto.getIdMetodoPago())
                .orElseThrow(() -> new EntityNotFoundException("Método de pago no encontrado"));
        if (!metodo.isActivo()) {
            throw new ConflictoException("El método de pago no está disponible");
        }

        // Solo el pago fisico del estudiante queda pendiente; en caja el admin cobra en el momento
        boolean reserva = metodo.isRequiereConfirmacion() && !usuario.esAdmin();
        AlquilerEntity alquiler = alquilerRepository.save(nuevoAlquiler(estudiante, casillero, reserva, usuario, ahora));
        casillero.asignar(reserva ? EstadoCasillero.RESERVADO : EstadoCasillero.OCUPADO);
        PagoEntity pago = pagoService.registrarInicial(alquiler, metodo, clave, usuario, ahora);
        if (alquiler.isCandadoEntregado()) {
            registroAuditoriaService.registrar(AccionAuditoria.CANDADO_ENTREGADO, "alquiler",
                    alquiler.getIdAlquiler(), usuario.idUsuario(), null);
        }
        return conPagoInicial(alquiler, pago);
    }

    /** CU-14: termina el alquiler sin deuda o con 2 cuotas vencidas; la deuda se conserva (RN-15). */
    @Transactional
    public ResponseAlquilerDTO liberar(Long id, String motivo, UsuarioAutenticado usuario) {
        AlquilerEntity alquiler = alquilerRepository.findParaActualizar(id)
                .orElseThrow(() -> new EntityNotFoundException("Alquiler no encontrado"));
        if (alquiler.getEstado() != EstadoAlquiler.ACTIVO) {
            throw new ConflictoException("Solo se puede liberar un alquiler activo");
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        cuotaService.emitirPendientes(alquiler, ahora.toLocalDate());
        deudaService.aplicarMora(alquiler, ahora);
        Deuda deuda = deudaService.calcular(alquiler, ahora);
        if (!deuda.sinSaldo() && deuda.mensualidadesVencidas(ahora.toLocalDate()) < CUOTAS_PARA_LIBERAR) {
            throw new ConflictoException("Tiene una deuda de " + deuda.total()
                    + " Bs. Solo se puede liberar sin deuda o con 2 cuotas vencidas");
        }
        alquiler.setEstado(EstadoAlquiler.FINALIZADO);
        alquiler.getCasillero().asignar(EstadoCasillero.LIBRE);
        registroAuditoriaService.registrar(AccionAuditoria.CASILLERO_LIBERADO, "alquiler",
                alquiler.getIdAlquiler(), usuario.idUsuario(), motivo == null || motivo.isBlank() ? null : motivo.trim());
        return conPagoInicial(alquiler);
    }

    @Transactional(readOnly = true)
    public List<ResponseAlquilerDTO> findAll() {
        return alquilerRepository.findAllByOrderByIdAlquilerDesc()
                .stream()
                .map(alquilerMapper::toResponseDTO)
                .toList();
    }

    /** Alquiler o reserva vigente del estudiante; si no tiene, el alquiler terminado que aun debe. */
    @Transactional(readOnly = true)
    public ResponseAlquilerDTO findMio(UsuarioAutenticado usuario) {
        if (usuario.esAdmin()) {
            throw new AccessDeniedException("Solo para estudiantes");
        }
        EstudianteEntity estudiante = estudianteService.resolver(usuario, null);
        AlquilerEntity alquiler = alquilerRepository.findByEstudianteAndEstadoIn(estudiante, VIGENTES)
                .or(() -> terminadoConDeuda(estudiante))
                .orElseThrow(() -> new EntityNotFoundException("No tienes un casillero alquilado ni reservado"));
        return conPagoInicial(alquiler);
    }

    @Transactional(readOnly = true)
    public ResponseAlquilerDTO findById(Long id, UsuarioAutenticado usuario) {
        return conPagoInicial(buscarPermitido(id, usuario));
    }

    /** CU-07 */
    @Transactional(readOnly = true)
    public ResponseDeudaDTO findDeuda(Long id, UsuarioAutenticado usuario) {
        AlquilerEntity alquiler = buscarPermitido(id, usuario);
        return alquilerMapper.toResponseDTO(alquiler.getIdAlquiler(),
                deudaService.calcular(alquiler, LocalDateTime.now(clock)));
    }

    private AlquilerEntity buscarPermitido(Long id, UsuarioAutenticado usuario) {
        AlquilerEntity alquiler = alquilerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Alquiler no encontrado"));
        estudianteService.resolver(usuario, alquiler.getEstudiante().getIdEstudiante());
        return alquiler;
    }

    private Optional<AlquilerEntity> terminadoConDeuda(EstudianteEntity estudiante) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        return alquilerRepository.findByEstudianteAndEstado(estudiante, EstadoAlquiler.FINALIZADO)
                .stream()
                .filter(a -> !deudaService.calcular(a, ahora).sinSaldo())
                .findFirst();
    }

    /** RN-01, y ademas no puede volver a alquilar si dejo deuda en un alquiler terminado. */
    private void validarPuedeAlquilar(EstudianteEntity estudiante) {
        if (alquilerRepository.existsByEstudianteAndEstadoIn(estudiante, VIGENTES)) {
            throw new ConflictoException("El estudiante ya tiene un casillero alquilado o reservado");
        }
        if (terminadoConDeuda(estudiante).isPresent()) {
            throw new ConflictoException("El estudiante tiene una deuda pendiente de un alquiler anterior");
        }
    }

    private AlquilerEntity nuevoAlquiler(EstudianteEntity estudiante, CasilleroEntity casillero, boolean reserva,
            UsuarioAutenticado usuario, LocalDateTime ahora) {
        LocalDate hoy = ahora.toLocalDate();
        AlquilerEntity alquiler = AlquilerEntity.builder()
                .estudiante(estudiante)
                .casillero(casillero)
                .estado(reserva ? EstadoAlquiler.RESERVADO : EstadoAlquiler.ACTIVO)
                .fechaInicio(reserva ? null : hoy)
                .venceReserva(reserva ? DiasHabiles.vencimientoPagoFisico(hoy) : null)
                .candadoEntregado(usuario.esAdmin())
                .build();
        agregarCuota(alquiler, TipoCuota.MENSUALIDAD, casillero.getZona().getPrecioMensual(), hoy);
        agregarCuota(alquiler, TipoCuota.CANDADO, configuracionCobroService.vigente().getPrecioCandado(), hoy);
        return alquiler;
    }

    private void agregarCuota(AlquilerEntity alquiler, TipoCuota tipo, BigDecimal monto, LocalDate periodo) {
        CuotaEntity cuota = CuotaEntity.builder()
                .alquiler(alquiler)
                .tipo(tipo)
                .monto(monto)
                .build();
        cuota.emitir(periodo);
        alquiler.getCuotas().add(cuota);
    }

    private ResponseAlquilerDTO repetido(PagoEntity pago, EstudianteEntity estudiante, CasilleroEntity casillero) {
        AlquilerEntity alquiler = pago.getAlquiler();
        boolean mismaOperacion = alquiler.getEstudiante().getIdEstudiante().equals(estudiante.getIdEstudiante())
                && alquiler.getCasillero().getIdCasillero().equals(casillero.getIdCasillero());
        if (!mismaOperacion) {
            throw new ConflictoException("La clave de idempotencia ya se usó en otra operación");
        }
        return conPagoInicial(alquiler, pago);
    }

    private ResponseAlquilerDTO conPagoInicial(AlquilerEntity alquiler) {
        return conPagoInicial(alquiler, pagoRepository.findFirstByAlquilerOrderByIdPagoAsc(alquiler).orElseThrow());
    }

    private ResponseAlquilerDTO conPagoInicial(AlquilerEntity alquiler, PagoEntity pago) {
        ResponseAlquilerDTO respuesta = alquilerMapper.toResponseDTO(alquiler);
        respuesta.setPagoInicial(pagoService.toResponseDTO(pago));
        return respuesta;
    }
}
