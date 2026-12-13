package com.casilleros.reserva_casilleros.common;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentacionTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void scalarSeAbreSinSesion() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/openapi")));
        mvc.perform(get("/api/docs/scalar.js")).andExpect(status().isOk());
    }

    @Test
    void todasLasRutasTienenResumenYSoloDosSonPublicas() throws Exception {
        String json = mvc.perform(get("/api/openapi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/estudiante'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/alquiler'].post.responses['201']").exists())
                .andReturn().getResponse().getContentAsString();

        Map<String, Map<String, Map<String, Object>>> rutas = JsonPath.read(json, "$.paths");
        rutas.forEach((ruta, metodos) -> metodos.forEach((metodo, datos) ->
                assertTrue(datos.containsKey("summary"), "Falta @Operation en " + metodo + " " + ruta)));
        long publicas = rutas.values().stream()
                .flatMap(metodos -> metodos.values().stream())
                .filter(datos -> datos.containsKey("security"))
                .count();
        assertTrue(publicas == 2, "Rutas marcadas como publicas: " + publicas);
    }
}
