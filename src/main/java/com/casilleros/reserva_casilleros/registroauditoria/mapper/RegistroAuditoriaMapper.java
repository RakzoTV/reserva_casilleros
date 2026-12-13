package com.casilleros.reserva_casilleros.registroauditoria.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.casilleros.reserva_casilleros.registroauditoria.dto.ResponseRegistroAuditoriaDTO;
import com.casilleros.reserva_casilleros.registroauditoria.entities.RegistroAuditoriaEntity;

@Mapper(componentModel = "spring")
public interface RegistroAuditoriaMapper {

    @Mapping(target = "usuario", source = "usuario.correo")
    ResponseRegistroAuditoriaDTO toResponseDTO(RegistroAuditoriaEntity registroAuditoriaEntity);
}
