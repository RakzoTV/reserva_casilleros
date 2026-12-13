package com.casilleros.reserva_casilleros.pago.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.casilleros.reserva_casilleros.pago.dto.ResponseCodigoDTO;
import com.casilleros.reserva_casilleros.pago.dto.ResponsePagoDTO;
import com.casilleros.reserva_casilleros.pago.entities.CodigoVerificacionEntity;
import com.casilleros.reserva_casilleros.pago.entities.PagoEntity;

@Mapper(componentModel = "spring")
public interface PagoMapper {

    @Mapping(target = "idAlquiler", source = "pagoEntity.alquiler.idAlquiler")
    @Mapping(target = "metodoPago", source = "pagoEntity.metodoPago.nombre")
    @Mapping(target = "numeroCasillero", source = "pagoEntity.alquiler.casillero.numero")
    @Mapping(target = "idEstudiante", source = "pagoEntity.alquiler.estudiante.idEstudiante")
    @Mapping(target = "nombres", source = "pagoEntity.alquiler.estudiante.usuario.nombres")
    @Mapping(target = "paterno", source = "pagoEntity.alquiler.estudiante.usuario.paterno")
    @Mapping(target = "limitePendiente", expression = "java(pagoEntity.limitePendiente())")
    @Mapping(target = "codigos", source = "codigos")
    @Mapping(target = "deudaRestante", ignore = true)
    ResponsePagoDTO toResponseDTO(PagoEntity pagoEntity, List<CodigoVerificacionEntity> codigos);

    ResponseCodigoDTO toResponseDTO(CodigoVerificacionEntity codigoVerificacionEntity);
}
