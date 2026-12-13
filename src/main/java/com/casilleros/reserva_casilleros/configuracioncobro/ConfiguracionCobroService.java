package com.casilleros.reserva_casilleros.configuracioncobro;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.configuracioncobro.dto.ResponseConfiguracionCobroDTO;
import com.casilleros.reserva_casilleros.configuracioncobro.dto.UpdateConfiguracionCobroDTO;
import com.casilleros.reserva_casilleros.configuracioncobro.entities.ConfiguracionCobroEntity;
import com.casilleros.reserva_casilleros.configuracioncobro.mapper.ConfiguracionCobroMapper;
import lombok.RequiredArgsConstructor;

/** Existe una sola configuracion: la crea el seed y el admin la edita. */
@Service
@RequiredArgsConstructor
public class ConfiguracionCobroService {

    private final ConfiguracionCobroRepository configuracionCobroRepository;
    private final ConfiguracionCobroMapper configuracionCobroMapper;

    /** Para uso de otros servicios (precio del candado, mora). */
    @Transactional(readOnly = true)
    public ConfiguracionCobroEntity vigente() {
        return configuracionCobroRepository.findFirstByOrderByIdConfiguracionCobroAsc()
                .orElseThrow(() -> new IllegalStateException("Falta la configuración de cobro"));
    }

    @Transactional(readOnly = true)
    public ResponseConfiguracionCobroDTO find() {
        return configuracionCobroMapper.toResponseDTO(vigente());
    }

    @Transactional
    public ResponseConfiguracionCobroDTO update(UpdateConfiguracionCobroDTO dto) {
        ConfiguracionCobroEntity entity = vigente();
        configuracionCobroMapper.updateEntityFromDTO(dto, entity);
        return configuracionCobroMapper.toResponseDTO(configuracionCobroRepository.save(entity));
    }
}
