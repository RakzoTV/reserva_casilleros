package com.casilleros.reserva_casilleros;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// La autenticacion es con JWT: no se usa el usuario por defecto de Spring Security
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ReservaCasillerosApplication {

	public static void main(String[] args) {
		SpringApplication.run(ReservaCasillerosApplication.class, args);
	}

}
