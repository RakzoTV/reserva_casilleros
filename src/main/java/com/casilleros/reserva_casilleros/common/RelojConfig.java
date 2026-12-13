package com.casilleros.reserva_casilleros.common;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Hora oficial del sistema. Usar siempre LocalDateTime.now(clock) o LocalDate.now(clock). */
@Configuration
public class RelojConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("America/La_Paz"));
    }
}
