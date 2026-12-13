package com.casilleros.reserva_casilleros.zona.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import com.casilleros.reserva_casilleros.zona.dto.CreateZonaDTO;
import com.casilleros.reserva_casilleros.zona.dto.ResponseZonaDTO;
import com.casilleros.reserva_casilleros.zona.dto.UpdateZonaDTO;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;

@Mapper(
    componentModel = "spring",
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface ZonaMapper {

    ResponseZonaDTO toResponseDTO(ZonaEntity zonaEntity);
    ZonaEntity toEntity(CreateZonaDTO zonaDTO);
    void updateEntityFromDTO(UpdateZonaDTO zonaDTO, @MappingTarget ZonaEntity zonaEntity);
}
