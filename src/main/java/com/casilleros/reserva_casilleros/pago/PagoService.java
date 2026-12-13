package com.casilleros.reserva_casilleros.pago;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.alquiler.AlquilerRepository;
import com.casilleros.reserva_casilleros.alquiler.Deuda;
import com.casilleros.reserva_casilleros.alquiler.DeudaService;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.common.SolicitudInvalidaException;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.pago.dto.CreatePagoDTO;
import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import com.casilleros.reserva_casilleros.pago.entities.CodigoVerificacionEntity;
import com.casilleros.reserva_casilleros.pago.entities.DetallePagoEntity;
import com.casilleros.reserva_casilleros.pago.entities.PagoEntity;
import com.casilleros.reserva_casilleros.pago.enums.EstadoPago;
import com.casilleros.reserva_casilleros.pago.enums.TipoCodigo;
import com.casilleros.reserva_casilleros.pago.mapper.PagoMapper;
import com.casilleros.reserva_casilleros.registroauditoria.RegistroAuditoriaService;
import com.casilleros.reserva_casilleros.registroauditoria.enums.AccionAuditoria;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.EstudianteService;
import com.casilleros.reserva_casilleros.usuario.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

/**
 * Toda operacion que cambia pagos bloquea primero la fila del alquiler: asi dos pagos
 * simultaneos no superan la deuda, ni se confirma un pago que se esta anulando.
 */
@Service
@RequiredArgsConstructor
public class PagoService {

    private static final String MOTIVO_VENCIDO = "Venció el plazo de 2 días hábiles sin pagar";

    private final PagoRepository pagoRepository;
    private final AlquilerRepository alquilerRepository;
    private final MetodoPagoRepository metodoPagoRepository;
    private final CodigoVerificacionRepository codigoVerificacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final CodigoVerificacionService codigoVerificacionService;
    private final DeudaService deudaService;
    private final EstudianteService estudianteService;
    private final RegistroAuditoriaService registroAuditoriaService;
    private final PagoMapper pagoMapper;
    private final Clock clock;

    // ---------------------------------------------------------------- CU-05

    /** Pago completo del primer mes y el candado (RN-04). Lo llama la creacion del alquiler. */
    @Transactional
    public PagoEntity registrarInicial(AlquilerEntity alquiler, MetodoPagoEntity metodo, UUID clave,
            UsuarioAutenticado usuario, LocalDateTime ahora) {
        Map<CuotaEntity, BigDecimal> aplicado = new LinkedHashMap<>();
        alquiler.getCuotas().forEach(cuota -> aplicado.put(cuota, cuota.getMonto()));
        PagoEntity pago = guardar(alquiler, metodo, clave, aplicado, usuario, ahora);
        // En caja el candado se entrega en el momento: no hace falta codigo de recojo
        if (pago.getEstado() == EstadoPago.CONFIRMADO && !usuario.esAdmin()) {
            codigoVerificacionService.generar(pago, TipoCodigo.RECOJO);
        }
        return pago;
    }

    /** Pago total o parcial de mensualidades (RN-11, RN-12). Repetir la clave devuelve el mismo pago. */
    @Transactional
    public ResponsePagoDTO registrar(CreatePagoDTO dto, UUID clave, UsuarioAutenticado usuario) {
        AlquilerEntity alquiler = bloquearAlquiler(dto.getIdAlquiler());
        estudianteService.resolver(usuario, alquiler.getEstudiante().getIdEstudiante());
        LocalDateTime ahora = LocalDateTime.now(clock);

        PagoEntity anterior = pagoRepository.findByClaveIdempotencia(clave).orElse(null);
        if (anterior != null) {
            return repetido(anterior, alquiler, dto, ahora);
        }
        if (alquiler.getEstado() != EstadoAlquiler.ACTIVO && alquiler.getEstado() != EstadoAlquiler.FINALIZADO) {
            throw new ConflictoException("El alquiler no admite pagos de mensualidades");
        }
        MetodoPagoEntity metodo = metodoPagoRepository.findById(dto.getIdMetodoPago())
                .orElseThrow(() -> new EntityNotFoundException("Método de pago no encontrado"));
        if (!metodo.isActivo()) {
            throw new ConflictoException("El método de pago no está disponible");
        }
        resolverPendiente(alquiler, ahora);

        deudaService.aplicarMora(alquiler, ahora);
        Deuda deuda = deudaService.calcular(alquiler, ahora);
        if (deuda.sinSaldo()) {
            throw new ConflictoException("No hay deuda por pagar");
        }
        if (dto.getMonto().compareTo(deuda.total()) > 0) {
            throw new SolicitudInvalidaException("El monto supera la deuda de " + deuda.total() + " Bs");
        }
        PagoEntity pago = guardar(alquiler, metodo, clave, repartir(dto.getMonto(), deuda), usuario, ahora);
        return conDeuda(pago, ahora);
    }

    /** RN-11: cubre primero la cuota mas antigua. */
    private Map<CuotaEntity, BigDecimal> repartir(BigDecimal monto, Deuda deuda) {
        Map<CuotaEntity, BigDecimal> aplicado = new LinkedHashMap<>();
        BigDecimal restante = monto;
        for (Deuda.CuotaPendiente pendiente : deuda.cuotas()) {
            if (restante.signum() == 0) {
                break;
            }
            BigDecimal parte = restante.min(pendiente.saldo());
            aplicado.put(pendiente.cuota(), parte);
            restante = restante.subtract(parte);
        }
        return aplicado;
    }

    /** Solo se permite un pago fisico pendiente por alquiler. Si el que hay ya vencio, se anula aqui mismo. */
    private void resolverPendiente(AlquilerEntity alquiler, LocalDateTime ahora) {
        anularVencido(alquiler, ahora);
        if (pagoRepository.findByAlquilerAndEstado(alquiler, EstadoPago.PENDIENTE).isPresent()) {
            throw new ConflictoException("Ya hay un pago físico pendiente. Págalo en caja o pide que lo anulen");
        }
    }

    private PagoEntity guardar(AlquilerEntity alquiler, MetodoPagoEntity metodo, UUID clave,
            Map<CuotaEntity, BigDecimal> aplicado, UsuarioAutenticado usuario, LocalDateTime ahora) {
        // El estudiante paga con QR (confirmado) o en fisico (pendiente); en caja el admin cobra en el momento
        boolean confirmado = usuario.esAdmin() || !metodo.isRequiereConfirmacion();
        boolean cobradoEnCaja = usuario.esAdmin() && metodo.isRequiereConfirmacion();

        PagoEntity pago = PagoEntity.builder()
                .alquiler(alquiler)
                .metodoPago(metodo)
                .monto(aplicado.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add))
                .estado(confirmado ? EstadoPago.CONFIRMADO : EstadoPago.PENDIENTE)
                .fecha(ahora)
                .claveIdempotencia(clave)
                .confirmadoPor(cobradoEnCaja ? usuarioRepository.getReferenceById(usuario.idUsuario()) : null)
                .build();
        aplicado.forEach((cuota, monto) -> pago.getDetalles().add(DetallePagoEntity.builder()
                .pago(pago)
                .cuota(cuota)
                .montoAplicado(monto)
                .build()));
        pagoRepository.save(pago);

        auditar(AccionAuditoria.PAGO_REGISTRADO, pago, usuario.idUsuario(), null);
        if (cobradoEnCaja) {
            auditar(AccionAuditoria.PAGO_CONFIRMADO, pago, usuario.idUsuario(), null);
        }
        if (!confirmado) {
            codigoVerificacionService.generar(pago, TipoCodigo.PAGO);
        }
        return pago;
    }

    private ResponsePagoDTO repetido(PagoEntity pago, AlquilerEntity alquiler, CreatePagoDTO dto, LocalDateTime ahora) {
        boolean mismaOperacion = pago.getAlquiler().getIdAlquiler().equals(alquiler.getIdAlquiler())
                && pago.getMonto().compareTo(dto.getMonto()) == 0;
        if (!mismaOperacion) {
            throw new ConflictoException("La clave de idempotencia ya se usó en otra operación");
        }
        return conDeuda(pago, ahora);
    }

    // ---------------------------------------------------------------- CU-08

    /** El estudiante ve solo sus pagos; el admin ve todos o los de un estudiante. */
    @Transactional(readOnly = true)
    public List<ResponsePagoDTO> findAll(Long idEstudiante, UsuarioAutenticado usuario) {
        List<PagoEntity> pagos;
        if (usuario.esAdmin() && idEstudiante == null) {
            pagos = pagoRepository.findAllByOrderByIdPagoDesc();
        } else {
            Long id = estudianteService.resolver(usuario, idEstudiante).getIdEstudiante();
            pagos = pagoRepository.findByAlquiler_Estudiante_IdEstudianteOrderByIdPagoDesc(id);
        }
        Map<Long, List<CodigoVerificacionEntity>> codigos = codigoVerificacionRepository
                .findByPagoInOrderByIdCodigoVerificacionAsc(pagos)
                .stream()
                .collect(Collectors.groupingBy(c -> c.getPago().getIdPago()));
        return pagos.stream()
                .map(p -> pagoMapper.toResponseDTO(p, codigos.getOrDefault(p.getIdPago(), List.of())))
                .toList();
    }

    // ---------------------------------------------------------------- CU-09

    /** El admin busca el pago con el codigo que muestra el estudiante. */
    @Transactional(readOnly = true)
    public ResponsePagoDTO findByCodigo(String valor) {
        return codigoVerificacionRepository.findByValor(normalizar(valor))
                .map(codigo -> toResponseDTO(codigo.getPago()))
                .orElseThrow(() -> new EntityNotFoundException("Código no encontrado"));
    }

    /** Registra que se recibio el dinero. Si es el pago inicial, el alquiler empieza hoy. */
    @Transactional
    public ResponsePagoDTO confirmar(Long idPago, UsuarioAutenticado usuario) {
        PagoEntity pago = bloquearPago(idPago);
        AlquilerEntity alquiler = pago.getAlquiler();
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (pago.getEstado() != EstadoPago.PENDIENTE) {
            throw new ConflictoException("El pago no está pendiente");
        }
        if (pago.vencido(ahora)) {
            throw new ConflictoException("El pago venció. El estudiante debe generar otro");
        }

        pago.setEstado(EstadoPago.CONFIRMADO);
        pago.setConfirmadoPor(usuarioRepository.getReferenceById(usuario.idUsuario()));
        codigoVerificacionRepository.findByPagoAndTipo(pago, TipoCodigo.PAGO).ifPresent(c -> c.setUsado(true));
        if (pago.esInicial()) {
            iniciarAlquiler(alquiler, ahora.toLocalDate());
            codigoVerificacionService.generar(pago, TipoCodigo.RECOJO);
        }
        auditar(AccionAuditoria.PAGO_CONFIRMADO, pago, usuario.idUsuario(), null);
        return conDeuda(pago, ahora);
    }

    private void iniciarAlquiler(AlquilerEntity alquiler, LocalDate hoy) {
        alquiler.setEstado(EstadoAlquiler.ACTIVO);
        alquiler.setFechaInicio(hoy);
        alquiler.setVenceReserva(null);
        alquiler.getCasillero().asignar(EstadoCasillero.OCUPADO);
        alquiler.getCuotas().forEach(cuota -> cuota.emitir(hoy));
    }

    // ---------------------------------------------------------------- CU-10

    @Transactional
    public ResponsePagoDTO entregarCandado(String valor, UsuarioAutenticado usuario) {
        String normalizado = normalizar(valor);
        AlquilerEntity alquiler = bloquearAlquiler(codigoVerificacionRepository.findIdAlquiler(normalizado)
                .orElseThrow(() -> new EntityNotFoundException("Código no encontrado")));
        CodigoVerificacionEntity codigo = codigoVerificacionRepository.findByValor(normalizado).orElseThrow();
        if (codigo.getTipo() != TipoCodigo.RECOJO) {
            throw new ConflictoException("Es un código de pago, no de recojo del candado");
        }
        if (codigo.isUsado() || alquiler.isCandadoEntregado()) {
            throw new ConflictoException("El candado ya fue entregado");
        }
        if (alquiler.getEstado() != EstadoAlquiler.ACTIVO || codigo.getPago().getEstado() != EstadoPago.CONFIRMADO) {
            throw new ConflictoException("El alquiler no está activo");
        }
        codigo.setUsado(true);
        alquiler.setCandadoEntregado(true);
        registroAuditoriaService.registrar(AccionAuditoria.CANDADO_ENTREGADO, "alquiler",
                alquiler.getIdAlquiler(), usuario.idUsuario(), null);
        return toResponseDTO(codigo.getPago());
    }

    // ---------------------------------------------------------------- CU-11

    /** RN-14: el pago no se borra. Anular el inicial cancela el alquiler (RN-18). */
    @Transactional
    public ResponsePagoDTO anular(Long idPago, String motivo, UsuarioAutenticado usuario) {
        PagoEntity pago = bloquearPago(idPago);
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (pago.getEstado() == EstadoPago.ANULADO) {
            throw new ConflictoException("El pago ya está anulado");
        }
        if (pago.esInicial()) {
            cancelarAlquiler(pago.getAlquiler(), motivo.trim(), usuario.idUsuario());
        } else {
            marcarAnulado(pago, usuario.idUsuario(), motivo.trim());
            deudaService.aplicarMora(pago.getAlquiler(), ahora);
        }
        return conDeuda(pago, ahora);
    }

    private void cancelarAlquiler(AlquilerEntity alquiler, String motivo, Long idUsuario) {
        if (alquiler.isCandadoEntregado()) {
            throw new ConflictoException("El candado ya fue entregado. Usa la liberación del casillero");
        }
        if (alquiler.getEstado() == EstadoAlquiler.FINALIZADO) {
            throw new ConflictoException("El alquiler ya terminó");
        }
        // Si hubo mensualidades tambien se anulan: todo el dinero se devuelve en persona
        for (PagoEntity pago : pagoRepository.findByAlquilerAndEstadoNot(alquiler, EstadoPago.ANULADO)) {
            marcarAnulado(pago, idUsuario, motivo);
        }
        alquiler.setEstado(EstadoAlquiler.CANCELADO);
        alquiler.getCasillero().asignar(EstadoCasillero.LIBRE);
        registroAuditoriaService.registrar(AccionAuditoria.ALQUILER_CANCELADO, "alquiler",
                alquiler.getIdAlquiler(), idUsuario, motivo);
    }

    // ---------------------------------------------------------------- CU-15

    /**
     * Anula el pago fisico pendiente si ya vencio. Si era el inicial, cancela la reserva y libera el casillero;
     * si era una mensualidad, el casillero sigue ocupado (RN-08, RN-16). Requiere el alquiler ya bloqueado.
     */
    @Transactional
    public void anularVencido(AlquilerEntity alquiler, LocalDateTime ahora) {
        PagoEntity pendiente = pagoRepository.findByAlquilerAndEstado(alquiler, EstadoPago.PENDIENTE).orElse(null);
        if (pendiente == null || !pendiente.vencido(ahora)) {
            return;
        }
        if (pendiente.esInicial()) {
            cancelarAlquiler(alquiler, MOTIVO_VENCIDO, null);
        } else {
            marcarAnulado(pendiente, null, MOTIVO_VENCIDO);
        }
        pagoRepository.flush();
    }

    private void marcarAnulado(PagoEntity pago, Long idUsuario, String motivo) {
        pago.setEstado(EstadoPago.ANULADO);
        auditar(AccionAuditoria.PAGO_ANULADO, pago, idUsuario, motivo);
    }

    // ---------------------------------------------------------------- apoyo

    @Transactional(readOnly = true)
    public ResponsePagoDTO toResponseDTO(PagoEntity pago) {
        return pagoMapper.toResponseDTO(pago, codigoVerificacionRepository.findByPagoOrderByIdCodigoVerificacionAsc(pago));
    }

    private ResponsePagoDTO conDeuda(PagoEntity pago, LocalDateTime ahora) {
        ResponsePagoDTO respuesta = toResponseDTO(pago);
        respuesta.setDeudaRestante(deudaService.calcular(pago.getAlquiler(), ahora).total());
        return respuesta;
    }

    private AlquilerEntity bloquearAlquiler(Long idAlquiler) {
        return alquilerRepository.findParaActualizar(idAlquiler)
                .orElseThrow(() -> new EntityNotFoundException("Alquiler no encontrado"));
    }

    private PagoEntity bloquearPago(Long idPago) {
        bloquearAlquiler(pagoRepository.findIdAlquiler(idPago)
                .orElseThrow(() -> new EntityNotFoundException("Pago no encontrado")));
        return pagoRepository.findById(idPago).orElseThrow();
    }

    private String normalizar(String codigo) {
        return codigo.trim().toUpperCase(Locale.ROOT);
    }

    private void auditar(AccionAuditoria accion, PagoEntity pago, Long idUsuario, String motivo) {
        registroAuditoriaService.registrar(accion, "pago", pago.getIdPago(), idUsuario, motivo);
    }
}
