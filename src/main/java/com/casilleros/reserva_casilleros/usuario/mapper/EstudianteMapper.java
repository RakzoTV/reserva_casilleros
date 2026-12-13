package com.casilleros.reserva_casilleros.usuario.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.casilleros.reserva_casilleros.usuario.dto.ResponseEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.entities.EstudianteEntity;

@Mapper(componentModel = "spring")
public interface EstudianteMapper {

    @Mapping(target = "idUsuario", source = "usuario.idUsuario")
    @Mapping(target = "nombres", source = "usuario.nombres")
    @Mapping(target = "paterno", source = "usuario.paterno")
    @Mapping(target = "materno", source = "usuario.materno")
    @Mapping(target = "correo", source = "usuario.correo")
    @Mapping(target = "telefono", source = "usuario.telefono")
    ResponseEstudianteDTO toResponseDTO(EstudianteEntity estudianteEntity);
}
