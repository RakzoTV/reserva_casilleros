package com.casilleros.reserva_casilleros.pago;

import java.security.SecureRandom;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.pago.entities.CodigoVerificacionEntity;
import com.casilleros.reserva_casilleros.pago.entities.PagoEntity;
import com.casilleros.reserva_casilleros.pago.enums.TipoCodigo;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CodigoVerificacionService {

    // Sin 0, O, 1, I ni L, que se confunden al dictarlos
    private static final String CARACTERES = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int LARGO = 8;

    private final CodigoVerificacionRepository codigoVerificacionRepository;
    private final SecureRandom azar = new SecureRandom();

    /** CU-06: PAGO identifica un pago fisico; RECOJO autoriza a entregar el candado. */
    @Transactional
    public CodigoVerificacionEntity generar(PagoEntity pago, TipoCodigo tipo) {
        String valor;
        do {
            valor = valorAlAzar();
        } while (codigoVerificacionRepository.existsByValor(valor));
        return codigoVerificacionRepository.save(CodigoVerificacionEntity.builder()
                .pago(pago)
                .tipo(tipo)
                .valor(valor)
                .build());
    }

    private String valorAlAzar() {
        StringBuilder valor = new StringBuilder(LARGO);
        for (int i = 0; i < LARGO; i++) {
            valor.append(CARACTERES.charAt(azar.nextInt(CARACTERES.length())));
        }
        return valor.toString();
    }
}
