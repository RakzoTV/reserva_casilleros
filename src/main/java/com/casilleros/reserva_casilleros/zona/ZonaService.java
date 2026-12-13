package com.casilleros.reserva_casilleros.zona;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.common.ConflictoException;
import com.casilleros.reserva_casilleros.zona.dto.CreateZonaDTO;
import com.casilleros.reserva_casilleros.zona.dto.ResponseZonaDTO;
import com.casilleros.reserva_casilleros.zona.dto.UpdateZonaDTO;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;
import com.casilleros.reserva_casilleros.zona.mapper.ZonaMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ZonaService {

    private final ZonaRepository zonaRepository;
    private final ZonaMapper zonaMapper;

    @Transactional
    public ResponseZonaDTO create(CreateZonaDTO dto) {
        dto.setNombre(dto.getNombre().trim());
        if (zonaRepository.existsByNombreIgnoreCase(dto.getNombre())) {
            throw new ConflictoException("Ya existe una zona con ese nombre");
        }
        return zonaMapper.toResponseDTO(zonaRepository.save(zonaMapper.toEntity(dto)));
    }

    @Transactional(readOnly = true)
    public List<ResponseZonaDTO> findAll() {
        return zonaRepository.findAllByOrderByIdZonaAsc()
                .stream()
                .map(zonaMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResponseZonaDTO findById(Long id) {
        return zonaMapper.toResponseDTO(buscar(id));
    }

    /** CU-13: el precio nuevo rige para las cuotas futuras; las ya emitidas guardan su propio monto. */
    @Transactional
    public ResponseZonaDTO update(Long id, UpdateZonaDTO dto) {
        ZonaEntity entity = buscar(id);
        zonaMapper.updateEntityFromDTO(dto, entity);
        return zonaMapper.toResponseDTO(zonaRepository.save(entity));
    }

    private ZonaEntity buscar(Long id) {
        return zonaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Zona no encontrada"));
    }
}
