package com.casilleros.reserva_casilleros.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.usuario.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;

/** Usa la base configurada; @Transactional deshace los datos de cada prueba. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AutenticacionTests {

    private static final String CORREO = "prueba.auth@test.local";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UsuarioRepository usuarioRepository;

    private ResultActions enviar(String ruta, String json) throws Exception {
        return mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions registrar(String correo, String registro) throws Exception {
        return enviar("/api/estudiante", """
                {"nombres":"Ana","paterno":"Rojas","materno":"Vargas","correo":"%s","password":"secreta1","registro":"%s"}
                """.formatted(correo, registro));
    }

    private ResultActions login(String correo, String password) throws Exception {
        return enviar("/api/auth/login", """
                {"correo":"%s","password":"%s"}
                """.formatted(correo, password));
    }

    private String token(String correo, String password) throws Exception {
        String json = login(correo, password).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.token");
    }

    @Test
    void adminInicialIniciaSesionYAccedeAlPanel() throws Exception {
        login("admin@gmail.com", "123456").andExpect(status().isOk()).andExpect(jsonPath("$.usuario.rol").value("ADMIN"));
        mvc.perform(get("/api/usuario").header("Authorization", token("admin@gmail.com", "123456")))
                .andExpect(status().isOk());
    }

    @Test
    void estudianteSeRegistraYSoloAccedeALoSuyo() throws Exception {
        registrar("Prueba.Auth@Test.local", "TEST-001")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value(CORREO))
                .andExpect(jsonPath("$.materno").value("Vargas"))
                .andExpect(content().string(not(containsString("password"))));
        assertTrue(usuarioRepository.findByCorreo(CORREO).orElseThrow().getPasswordHash().startsWith("$2"));

        String token = token("PRUEBA.auth@test.local", "secreta1");
        mvc.perform(get("/api/auth/perfil").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"));
        mvc.perform(get("/api/usuario").header("Authorization", token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Acceso denegado"));
    }

    @Test
    void rechazaCorreoORegistroRepetido() throws Exception {
        registrar(CORREO, "TEST-001").andExpect(status().isCreated());
        registrar(CORREO, "TEST-002").andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una cuenta con ese correo"));
        registrar("otro.auth@test.local", "TEST-001").andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe una cuenta con ese registro universitario"));
    }

    @Test
    void rechazaDatosInvalidos() throws Exception {
        enviar("/api/estudiante", """
                {"correo":"no-es-correo","password":"123"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombres").exists())
                .andExpect(jsonPath("$.errores.materno").exists())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.password").exists())
                .andExpect(jsonPath("$.errores.registro").exists());
        enviar("/api/auth/login", "{roto").andExpect(status().isBadRequest());
    }

    @Test
    void credencialesIncorrectasDanElMismoError() throws Exception {
        login("admin@gmail.com", "incorrecta").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));
        login("nadie@test.local", "123456").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));
    }

    @Test
    void sinTokenOConTokenAlteradoPideIniciarSesion() throws Exception {
        mvc.perform(get("/api/auth/perfil")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Debes iniciar sesión"));
        mvc.perform(get("/api/auth/perfil").header("Authorization", token("admin@gmail.com", "123456") + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void corsSoloAceptaElFrontend() throws Exception {
        mvc.perform(options("/api/alquiler")
                        .header("Origin", "http://localhost:4007")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type,idempotency-key"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4007"));
        // Un 401 tambien debe llevar la cabecera: si no, el navegador le oculta el error a la pagina
        mvc.perform(get("/api/casillero").header("Origin", "http://localhost:4007"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4007"));
        mvc.perform(get("/api/casillero").header("Origin", "http://otro-sitio.com"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
