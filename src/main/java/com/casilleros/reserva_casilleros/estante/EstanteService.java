package com.casilleros.reserva_casilleros.estante;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.estante.dto.ResponseEstanteDTO;
import com.casilleros.reserva_casilleros.estante.entities.EstanteEntity;
import com.casilleros.reserva_casilleros.estante.mapper.EstanteMapper;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EstanteService {

    /** Lugar dentro del estante, contando desde 1. */
    private record Posicion(int fila, int columna) {
    }

    private final EstanteRepository estanteRepository;
    private final CasilleroRepository casilleroRepository;
    private final EstanteMapper estanteMapper;

    @Transactional(readOnly = true)
    public List<ResponseEstanteDTO> findAll() {
        return estanteRepository.findAllByOrderByCodigoAsc()
                .stream()
                .map(estanteMapper::toResponseDTO)
                .toList();
    }

    /** Crea un casillero en cada lugar vacio, con los numeros que siguen. */
    @Transactional
    public void completar(EstanteEntity estante) {
        int numero = casilleroRepository.ultimoNumero();
        List<CasilleroEntity> nuevos = new ArrayList<>();
        for (Posicion lugar : lugaresVacios(estante)) {
            numero++;
            nuevos.add(CasilleroEntity.builder()
                    .numero(numero)
                    .zona(estante.getZona())
                    .estante(estante)
                    .fila(lugar.fila())
                    .columna(lugar.columna())
                    .build());
        }
        casilleroRepository.saveAll(nuevos);
    }

    private List<Posicion> lugaresVacios(EstanteEntity estante) {
        Set<Posicion> usados = new HashSet<>();
        for (CasilleroEntity casillero : casilleroRepository.findByEstante(estante)) {
            usados.add(new Posicion(casillero.getFila(), casillero.getColumna()));
        }
        List<Posicion> vacios = new ArrayList<>();
        for (int fila = 1; fila <= estante.getFilas(); fila++) {
            for (int columna = 1; columna <= estante.getColumnas(); columna++) {
                Posicion lugar = new Posicion(fila, columna);
                if (!usados.contains(lugar)) {
                    vacios.add(lugar);
                }
            }
        }
        return vacios;
    }
}
