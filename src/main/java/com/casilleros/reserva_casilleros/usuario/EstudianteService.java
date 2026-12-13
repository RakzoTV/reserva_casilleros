package com.casilleros.reserva_casilleros.usuario;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.common.SolicitudInvalidaException;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.dto.CreateEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.dto.ResponseEstudianteDTO;
import com.casilleros.reserva_casilleros.usuario.entities.EstudianteEntity;
import com.casilleros.reserva_casilleros.usuario.entities.RolEntity;
import com.casilleros.reserva_casilleros.usuario.entities.UsuarioEntity;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import com.casilleros.reserva_casilleros.usuario.mapper.EstudianteMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EstudianteService {

    private final EstudianteRepository estudianteRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final EstudianteMapper estudianteMapper;
    private final PasswordEncoder passwordEncoder;

    /** CU-01: crea el usuario y sus datos de estudiante. El rol siempre es ESTUDIANTE. */
    @Transactional
    public ResponseEstudianteDTO create(CreateEstudianteDTO dto) {
        String correo = UsuarioEntity.normalizarCorreo(dto.getCorreo());
        String registro = dto.getRegistro().trim();
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new ConflictoException("Ya existe una cuenta con ese correo");
        }
        if (estudianteRepository.existsByRegistro(registro)) {
            throw new ConflictoException("Ya existe una cuenta con ese registro universitario");
        }
        RolEntity rol = rolRepository.findByNombre(NombreRol.ESTUDIANTE)
                .orElseThrow(() -> new IllegalStateException("Falta el rol ESTUDIANTE"));

        UsuarioEntity usuario = usuarioRepository.save(UsuarioEntity.builder()
                .nombres(dto.getNombres().trim())
                .paterno(dto.getPaterno().trim())
                .materno(vacioANull(dto.getMaterno()))
                .correo(correo)
                .passwordHash(passwordEncoder.encode(dto.getPassword()))
                .telefono(vacioANull(dto.getTelefono()))
                .rol(rol)
                .build());
        EstudianteEntity estudiante = estudianteRepository.save(EstudianteEntity.builder()
                .usuario(usuario)
                .registro(registro)
                .build());
        return estudianteMapper.toResponseDTO(estudiante);
    }

    @Transactional(readOnly = true)
    public List<ResponseEstudianteDTO> findAll() {
        return estudianteRepository.findAll()
                .stream()
                .map(estudianteMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResponseEstudianteDTO findById(Long id) {
        return estudianteRepository.findById(id)
                .map(estudianteMapper::toResponseDTO)
                .orElseThrow(() -> new EntityNotFoundException("Estudiante no encontrado"));
    }

    /**
     * Estudiante sobre el que se opera: el admin debe elegirlo; el estudiante solo puede ser el mismo.
     */
    @Transactional(readOnly = true)
    public EstudianteEntity resolver(UsuarioAutenticado usuario, Long idEstudiante) {
        if (usuario.esAdmin()) {
            if (idEstudiante == null) {
                throw new SolicitudInvalidaException("Debes elegir al estudiante");
            }
            return estudianteRepository.findById(idEstudiante)
                    .orElseThrow(() -> new EntityNotFoundException("Estudiante no encontrado"));
        }
        EstudianteEntity propio = estudianteRepository.findByUsuario_IdUsuario(usuario.idUsuario())
                .orElseThrow(() -> new EntityNotFoundException("Estudiante no encontrado"));
        if (idEstudiante != null && !idEstudiante.equals(propio.getIdEstudiante())) {
            throw new AccessDeniedException("No puedes operar por otro estudiante");
        }
        return propio;
    }

    private String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
