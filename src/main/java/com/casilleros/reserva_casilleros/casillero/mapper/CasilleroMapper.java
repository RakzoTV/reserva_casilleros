package com.casilleros.reserva_casilleros.casillero.mapper;

import java.time.LocalDateTime;

import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.casilleros.reserva_casilleros.casillero.dto.ResponseCasilleroDTO;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;

@Mapper(componentModel = "spring")
public interface CasilleroMapper {

    @Mapping(target = "idEstante", source = "estante.idEstante")
    @Mapping(target = "idZona", source = "zona.idZona")
    @Mapping(target = "zona", source = "zona.nombre")
    @Mapping(target = "precioMensual", source = "zona.precioMensual")
    @Mapping(target = "estado", expression = "java(casilleroEntity.estadoVigente(ahora))")
    ResponseCasilleroDTO toResponseDTO(CasilleroEntity casilleroEntity, @Context LocalDateTime ahora);
}
