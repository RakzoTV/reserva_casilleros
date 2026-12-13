package com.casilleros.reserva_casilleros.casillero;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.casillero.dto.CreateCasilleroDTO;
import com.casilleros.reserva_casilleros.casillero.dto.ResponseCasilleroDTO;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.casillero.mapper.CasilleroMapper;
import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.zona.ZonaRepository;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CasilleroService {

    private final CasilleroRepository casilleroRepository;
    private final ZonaRepository zonaRepository;
    private final CasilleroMapper casilleroMapper;
    private final Clock clock;

    /** CU-12: el casillero nuevo empieza LIBRE. */
    @Transactional
    public ResponseCasilleroDTO create(CreateCasilleroDTO dto) {
        if (casilleroRepository.existsByNumero(dto.getNumero())) {
            throw new ConflictoException("Ya existe un casillero con ese número");
        }
        ZonaEntity zona = zonaRepository.findById(dto.getIdZona())
                .orElseThrow(() -> new EntityNotFoundException("Zona no encontrada"));
        CasilleroEntity entity = casilleroRepository.save(CasilleroEntity.builder()
                .numero(dto.getNumero())
                .zona(zona)
                .build());
        return casilleroMapper.toResponseDTO(entity, LocalDateTime.now(clock));
    }

    /** CU-03: datos del mapa. */
    @Transactional(readOnly = true)
    public List<ResponseCasilleroDTO> findAll() {
        LocalDateTime ahora = LocalDateTime.now(clock);
        return casilleroRepository.findAllByOrderByNumeroAsc()
                .stream()
                .map(c -> casilleroMapper.toResponseDTO(c, ahora))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResponseCasilleroDTO findById(Long id) {
        return casilleroRepository.findById(id)
                .map(c -> casilleroMapper.toResponseDTO(c, LocalDateTime.now(clock)))
                .orElseThrow(() -> new EntityNotFoundException("Casillero no encontrado"));
    }
}
