package com.casilleros.reserva_casilleros.metodopago;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.metodopago.dto.ResponseMetodoPagoDTO;
import com.casilleros.reserva_casilleros.metodopago.dto.UpdateMetodoPagoDTO;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.metodopago.mapper.MetodoPagoMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MetodoPagoService {

    private final MetodoPagoRepository metodoPagoRepository;
    private final MetodoPagoMapper metodoPagoMapper;

    /** El admin ve todos; el estudiante, solo los activos. */
    @Transactional(readOnly = true)
    public List<ResponseMetodoPagoDTO> findAll(boolean incluirInactivos) {
        return metodoPagoRepository.findAllByOrderByIdMetodoPagoAsc()
                .stream()
                .filter(m -> incluirInactivos || m.isActivo())
                .map(metodoPagoMapper::toResponseDTO)
                .toList();
    }

    /** CU-13: activa o desactiva el metodo. */
    @Transactional
    public ResponseMetodoPagoDTO update(Long id, UpdateMetodoPagoDTO dto) {
        MetodoPagoEntity entity = metodoPagoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Método de pago no encontrado"));
        entity.setActivo(dto.getActivo());
        return metodoPagoMapper.toResponseDTO(metodoPagoRepository.save(entity));
    }
}
