package com.casilleros.reserva_casilleros.alquiler.mapper;

import java.math.BigDecimal;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.casilleros.reserva_casilleros.alquiler.Deuda;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseAlquilerDTO;
import com.casilleros.reserva_casilleros.alquiler.dto.ResponseDeudaDTO;
import com.casilleros.reserva_casilleros.alquiler.entities.AlquilerEntity;
import com.casilleros.reserva_casilleros.alquiler.enums.TipoCuota;

@Mapper(componentModel = "spring")
public interface AlquilerMapper {

    @Mapping(target = "idCasillero", source = "casillero.idCasillero")
    @Mapping(target = "numeroCasillero", source = "casillero.numero")
    @Mapping(target = "zona", source = "casillero.zona.nombre")
    @Mapping(target = "estante", source = "casillero.estante.codigo")
    @Mapping(target = "idEstudiante", source = "estudiante.idEstudiante")
    @Mapping(target = "registro", source = "estudiante.registro")
    @Mapping(target = "nombres", source = "estudiante.usuario.nombres")
    @Mapping(target = "paterno", source = "estudiante.usuario.paterno")
    @Mapping(target = "pagoInicial", ignore = true)
    ResponseAlquilerDTO toResponseDTO(AlquilerEntity alquilerEntity);

    @Mapping(target = "idCuota", source = "cuota.idCuota")
    @Mapping(target = "tipo", source = "cuota.tipo")
    @Mapping(target = "periodo", source = "cuota.periodo")
    @Mapping(target = "fechaVencimiento", source = "cuota.fechaVencimiento")
    @Mapping(target = "monto", source = "cuota.monto")
    @Mapping(target = "mora", source = "mora")
    ResponseDeudaDTO.CuotaDTO toResponseDTO(Deuda.CuotaPendiente cuotaPendiente);

    default ResponseDeudaDTO toResponseDTO(Long idAlquiler, Deuda deuda) {
        return ResponseDeudaDTO.builder()
                .idAlquiler(idAlquiler)
                .mesesAdeudados(deuda.cuotas().stream()
                        .filter(c -> c.cuota().getTipo() == TipoCuota.MENSUALIDAD).count())
                .totalMora(deuda.cuotas().stream()
                        .map(Deuda.CuotaPendiente::mora).reduce(BigDecimal.ZERO, BigDecimal::add))
                .total(deuda.total())
                .cuotas(deuda.cuotas().stream().map(this::toResponseDTO).toList())
                .build();
    }
}
