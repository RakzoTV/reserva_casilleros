package com.casilleros.reserva_casilleros.alquiler.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;
import lombok.*;

/** Con total en cero, el estudiante no tiene deuda. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResponseDeudaDTO {

    private Long idAlquiler;
    private long mesesAdeudados;
    private BigDecimal totalMora;
    private BigDecimal total;
    private List<CuotaDTO> cuotas;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CuotaDTO {

        private Long idCuota;
        private TipoCuota tipo;
        private LocalDate periodo;
        private LocalDate fechaVencimiento;
        private BigDecimal monto;
        private BigDecimal mora;
        private BigDecimal pagado;
        private BigDecimal saldo;
    }
}
