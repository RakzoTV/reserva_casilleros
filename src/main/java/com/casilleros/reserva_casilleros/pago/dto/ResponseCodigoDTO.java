package com.casilleros.reserva_casilleros.pago.dto;

import com.casilleros.reserva_casilleros.pago.enums.TipoCodigo;
import lombok.*;

/** El frontend muestra "valor" como texto y como QR. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseCodigoDTO {

    private TipoCodigo tipo;
    private String valor;
    private boolean usado;
}
