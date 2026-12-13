package com.casilleros.reserva_casilleros.estante.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.casilleros.reserva_casilleros.estante.dto.ResponseEstanteDTO;
import com.casilleros.reserva_casilleros.estante.entities.EstanteEntity;

@Mapper(componentModel = "spring")
public interface EstanteMapper {

    @Mapping(target = "idZona", source = "zona.idZona")
    @Mapping(target = "zona", source = "zona.nombre")
    @Mapping(target = "precioMensual", source = "zona.precioMensual")
    ResponseEstanteDTO toResponseDTO(EstanteEntity estanteEntity);
}
