package com.casilleros.reserva_casilleros.alquiler;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.entities.CuotaEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.EstadoAlquiler;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CuotaService {

    private final CuotaRepository cuotaRepository;

    /**
     * RN-09: emite una mensualidad cada mes, el mismo dia en que empezo el alquiler.
     * Crea solo las que faltan hasta hoy, aunque el sistema haya estado apagado. Repetirlo no las duplica.
     */
    @Transactional
    public void emitirPendientes(AlquilerEntity alquiler, LocalDate hoy) {
        if (alquiler.getEstado() != EstadoAlquiler.ACTIVO) {
            return;
        }
        Set<LocalDate> emitidas = cuotaRepository.findByAlquilerOrderByPeriodoAscIdCuotaAsc(alquiler)
                .stream()
                .filter(c -> c.getTipo() == TipoCuota.MENSUALIDAD)
                .map(CuotaEntity::getPeriodo)
                .collect(Collectors.toSet());
        BigDecimal precio = alquiler.getCasillero().getZona().getPrecioMensual();

        // Se suma siempre desde el inicio: si empezo un 31, en febrero cae el 28 y en marzo vuelve al 31
        int mes = 1;
        LocalDate periodo = alquiler.getFechaInicio().plusMonths(mes);
        while (!periodo.isAfter(hoy)) {
            if (!emitidas.contains(periodo)) {
                CuotaEntity cuota = CuotaEntity.builder()
                        .alquiler(alquiler)
                        .tipo(TipoCuota.MENSUALIDAD)
                        .monto(precio)
                        .build();
                cuota.emitir(periodo);
                cuotaRepository.save(cuota);
            }
            mes++;
            periodo = alquiler.getFechaInicio().plusMonths(mes);
        }
    }
}
