package com.casilleros.reserva_casilleros.tareas;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.casilleros.reserva_casilleros.alquiler.AlquilerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** El "Temporizador" de los casos de uso. Corre cada dia a las 00:05 y tambien al arrancar el sistema. */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class TareasProgramadas {

    private final AlquilerRepository alquilerRepository;
    private final TareasService tareasService;
    private final Clock clock;

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 5 0 * * *", zone = "America/La_Paz")
    public void ponerAlDiaAlquileres() {
        LocalDateTime ahora = LocalDateTime.now(clock);
        // Cada alquiler va en su propia transaccion: si uno falla, los demas se procesan igual
        for (Long id : alquilerRepository.findIdsNoCancelados()) {
            try {
                tareasService.ponerAlDia(id, ahora);
            } catch (RuntimeException ex) {
                log.error("No se pudo poner al dia el alquiler {}", id, ex);
            }
        }
    }
}
