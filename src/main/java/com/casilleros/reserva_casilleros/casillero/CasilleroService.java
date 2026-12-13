package com.casilleros.reserva_casilleros.casillero;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.casillero.dto.ResponseCasilleroDTO;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.casillero.mapper.CasilleroMapper;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.registroauditoria.RegistroAuditoriaService;
import com.casilleros.reserva_casilleros.registroauditoria.enums.AccionAuditoria;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CasilleroService {

    private final CasilleroRepository casilleroRepository;
    private final RegistroAuditoriaService registroAuditoriaService;
    private final CasilleroMapper casilleroMapper;
    private final Clock clock;

    /** CU-03: datos del mapa. */
    @Transactional(readOnly = true)
    public List<ResponseCasilleroDTO> findAll(UsuarioAutenticado usuario) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        return casilleroRepository.findAllByOrderByNumeroAsc()
                .stream()
                .map(c -> paraUsuario(c, ahora, usuario))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResponseCasilleroDTO findById(Long id, UsuarioAutenticado usuario) {
        return casilleroRepository.findById(id)
                .map(c -> paraUsuario(c, LocalDateTime.now(clock), usuario))
                .orElseThrow(() -> new EntityNotFoundException("Casillero no encontrado"));
    }

    /** CU-12: lo deja fuera de servicio. Solo si esta libre, para no quitarselo a un estudiante. */
    @Transactional
    public ResponseCasilleroDTO inhabilitar(Long id, String motivo, UsuarioAutenticado usuario) {
        CasilleroEntity casillero = buscarParaActualizar(id);
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (casillero.estadoVigente(ahora) != EstadoCasillero.LIBRE) {
            throw new ConflictoException("Solo se puede inhabilitar un casillero libre");
        }
        casillero.inhabilitar(motivo.trim());
        registrar(AccionAuditoria.CASILLERO_INHABILITADO, casillero, usuario, casillero.getMotivoInhabilitado());
        return casilleroMapper.toResponseDTO(casillero, ahora);
    }

    /** CU-12: vuelve a ofrecerlo. */
    @Transactional
    public ResponseCasilleroDTO habilitar(Long id, UsuarioAutenticado usuario) {
        CasilleroEntity casillero = buscarParaActualizar(id);
        if (casillero.getEstado() != EstadoCasillero.INHABILITADO) {
            throw new ConflictoException("El casillero no está inhabilitado");
        }
        casillero.asignar(EstadoCasillero.LIBRE);
        registrar(AccionAuditoria.CASILLERO_HABILITADO, casillero, usuario, null);
        return casilleroMapper.toResponseDTO(casillero, LocalDateTime.now(clock));
    }

    private void registrar(AccionAuditoria accion, CasilleroEntity casillero, UsuarioAutenticado usuario, String motivo) {
        registroAuditoriaService.registrar(accion, "casillero", casillero.getIdCasillero(), usuario.idUsuario(), motivo);
    }

    private CasilleroEntity buscarParaActualizar(Long id) {
        return casilleroRepository.findParaActualizar(id)
                .orElseThrow(() -> new EntityNotFoundException("Casillero no encontrado"));
    }

    private ResponseCasilleroDTO paraUsuario(CasilleroEntity casillero, LocalDateTime ahora, UsuarioAutenticado usuario) {
        ResponseCasilleroDTO dto = casilleroMapper.toResponseDTO(casillero, ahora);
        if (!usuario.esAdmin()) {
            dto.setMotivoInhabilitado(null);
        }
        return dto;
    }
}
