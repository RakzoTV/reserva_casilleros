package com.casilleros.reserva_casilleros.configuracioncobro.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import com.casilleros.reserva_casilleros.configuracioncobro.dto.ResponseConfiguracionCobroDTO;
import com.casilleros.reserva_casilleros.configuracioncobro.dto.UpdateConfiguracionCobroDTO;
import com.casilleros.reserva_casilleros.configuracioncobro.entities.ConfiguracionCobroEntity;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ConfiguracionCobroMapper {

    ResponseConfiguracionCobroDTO toResponseDTO(ConfiguracionCobroEntity configuracionCobroEntity);
    void updateEntityFromDTO(UpdateConfiguracionCobroDTO configuracionCobroDTO, @MappingTarget ConfiguracionCobroEntity configuracionCobroEntity);
}
