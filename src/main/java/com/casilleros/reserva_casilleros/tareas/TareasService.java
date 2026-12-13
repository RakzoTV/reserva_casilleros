package com.casilleros.reserva_casilleros.tareas;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.alquiler.AlquilerRepository;
import com.casilleros.reserva_casilleros.alquiler.CuotaService;
import com.casilleros.reserva_casilleros.alquiler.DeudaService;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.pago.PagoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TareasService {

    private final AlquilerRepository alquilerRepository;
    private final PagoService pagoService;
    private final CuotaService cuotaService;
    private final DeudaService deudaService;

    /**
     * Pone al dia un alquiler: anula lo vencido, emite las cuotas que faltan y aplica la mora, en ese orden.
     * Bloquea la fila y vuelve a mirar el estado, por si el admin confirmo el pago en ese momento.
     */
    @Transactional
    public void ponerAlDia(Long idAlquiler, LocalDateTime ahora) {
        AlquilerEntity alquiler = alquilerRepository.findParaActualizar(idAlquiler).orElseThrow();
        pagoService.anularVencido(alquiler, ahora);
        cuotaService.emitirPendientes(alquiler, ahora.toLocalDate());
        deudaService.aplicarMora(alquiler, ahora);
    }
}
