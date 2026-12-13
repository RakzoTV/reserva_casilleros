package com.casilleros.reserva_casilleros.estante;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.casillero.CasilleroRepository;
import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.estante.entities.EstanteEntity;
import com.casilleros.reserva_casilleros.zona.ZonaRepository;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;

/** Usa la base configurada; @Transactional deshace los datos de cada prueba. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EstanteTests {

    @Autowired private MockMvc mvc;
    @Autowired private EstanteService estanteService;
    @Autowired private EstanteRepository estanteRepository;
    @Autowired private CasilleroRepository casilleroRepository;
    @Autowired private ZonaRepository zonaRepository;

    @Test
    void elPlanoTieneNueveEstantesDeCuatroPorDiez() {
        var plano = estanteService.findAll();
        assertEquals(List.of("A", "B", "C", "D", "E", "F", "G", "H", "I"), plano.stream().map(e -> e.getCodigo()).toList());
        for (EstanteEntity estante : estanteRepository.findAll()) {
            List<CasilleroEntity> casilleros = casilleroRepository.findByEstante(estante);
            assertEquals(40, casilleros.size());
            assertTrue(casilleros.stream().allMatch(c -> c.getZona().getIdZona().equals(estante.getZona().getIdZona())));
        }
    }

    @Test
    void completarLlenaSoloLosLugaresVacios() {
        ZonaEntity zona = zonaRepository.save(ZonaEntity.builder()
                .nombre("Zona de prueba").precioMensual(new BigDecimal("30.00")).build());
        EstanteEntity estante = estanteRepository.save(
                EstanteEntity.builder().codigo("ZZ").zona(zona).filas(2).columnas(3).build());
        int ultimo = casilleroRepository.ultimoNumero();
        casilleroRepository.save(CasilleroEntity.builder().numero(ultimo + 1).zona(zona).estante(estante).fila(1).columna(2).build());
        estanteService.completar(estante);
        estanteService.completar(estante);
        List<CasilleroEntity> casilleros = casilleroRepository.findByEstante(estante);
        assertEquals(6, casilleros.size());
        assertEquals(6, new HashSet<>(casilleros.stream().map(c -> c.getFila() + "-" + c.getColumna()).toList()).size());
        assertEquals(ultimo + 6, casilleroRepository.ultimoNumero());
    }

    @Test
    void elEstudiantePuedeVerElPlano() throws Exception {
        mvc.perform(get("/api/estante").with(user("e").roles("ESTUDIANTE"))).andExpect(status().isOk());
    }
}
