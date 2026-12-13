package com.casilleros.reserva_casilleros.usuario.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.casilleros.reserva_casilleros.usuario.dto.ResponseUsuarioDTO;
import com.casilleros.reserva_casilleros.usuario.entities.UsuarioEntity;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {

    @Mapping(target = "rol", source = "rol.nombre")
    ResponseUsuarioDTO toResponseDTO(UsuarioEntity usuarioEntity);
}
