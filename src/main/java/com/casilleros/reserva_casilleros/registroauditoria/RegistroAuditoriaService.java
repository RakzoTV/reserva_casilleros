package com.casilleros.reserva_casilleros.registroauditoria;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.registroauditoria.dto.ResponseRegistroAuditoriaDTO;
import com.casilleros.reserva_casilleros.registroauditoria.entities.RegistroAuditoriaEntity;
import com.casilleros.reserva_casilleros.registroauditoria.enums.AccionAuditoria;
import com.casilleros.reserva_casilleros.registroauditoria.mapper.RegistroAuditoriaMapper;
import com.casilleros.reserva_casilleros.usuario.UsuarioRepository;
import lombok.RequiredArgsConstructor;

/** Solo se agregan registros: nunca se editan ni se borran (RNF-08). */
@Service
@RequiredArgsConstructor
public class RegistroAuditoriaService {

    private final RegistroAuditoriaRepository registroAuditoriaRepository;
    private final RegistroAuditoriaMapper registroAuditoriaMapper;
    private final UsuarioRepository usuarioRepository;

    /**
     * Se guarda en la misma transaccion que la operacion: si esta falla, tampoco queda el registro.
     *
     * @param idUsuario quien lo hizo; null si fue el temporizador
     * @param motivo    opcional
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(AccionAuditoria accion, String entidad, Long entidadId, Long idUsuario, String motivo) {
        registroAuditoriaRepository.save(RegistroAuditoriaEntity.builder()
                .accion(accion.name())
                .entidad(entidad)
                .entidadId(entidadId)
                .usuario(idUsuario == null ? null : usuarioRepository.getReferenceById(idUsuario))
                .motivo(motivo)
                .build());
    }

    @Transactional(readOnly = true)
    public List<ResponseRegistroAuditoriaDTO> findAll() {
        return registroAuditoriaRepository.findAllByOrderByIdRegistroAuditoriaDesc()
                .stream()
                .map(registroAuditoriaMapper::toResponseDTO)
                .toList();
    }
}
