package com.casilleros.reserva_casilleros.metodopago.mapper;

import org.mapstruct.Mapper;

import com.casilleros.reserva_casilleros.metodopago.dto.ResponseMetodoPagoDTO;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;

@Mapper(componentModel = "spring")
public interface MetodoPagoMapper {

    ResponseMetodoPagoDTO toResponseDTO(MetodoPagoEntity metodoPagoEntity);
}
