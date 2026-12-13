package com.casilleros.reserva_casilleros.casillero;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.casilleros.reserva_casilleros.casillero.entities.CasilleroEntity;
import com.casilleros.reserva_casilleros.casillero.enums.EstadoCasillero;
import com.casilleros.reserva_casilleros.metodopago.MetodoPagoRepository;
import com.casilleros.reserva_casilleros.metodopago.entities.MetodoPagoEntity;
import com.casilleros.reserva_casilleros.security.UsuarioAutenticado;
import com.casilleros.reserva_casilleros.usuario.enums.NombreRol;
import com.casilleros.reserva_casilleros.zona.ZonaRepository;
import com.casilleros.reserva_casilleros.zona.entities.ZonaEntity;

/** Usa la base configurada; @Transactional deshace los datos de cada prueba. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CasillerosYTarifasTests {

    private static final int NUMERO = 900001;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ZonaRepository zonaRepository;
    @Autowired
    private CasilleroRepository casilleroRepository;
    @Autowired
    private MetodoPagoRepository metodoPagoRepository;
    @Autowired
    private Clock clock;

    private ZonaEntity zona;

    @BeforeEach
    void crearZona() {
        zona = zonaRepository.save(ZonaEntity.builder()
                .nombre("Zona de prueba").precioMensual(new BigDecimal("33.50")).build());
    }

    private ResultActions como(NombreRol rol, MockHttpServletRequestBuilder solicitud) throws Exception {
        var permisos = List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
        var sesion = new UsernamePasswordAuthenticationToken(new UsuarioAutenticado(0L, rol), null, permisos);
        return mvc.perform(solicitud.with(authentication(sesion)));
    }

    private ResultActions admin(MockHttpServletRequestBuilder solicitud, String json) throws Exception {
        return como(NombreRol.ADMIN, solicitud.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions registrarCasillero(int numero, Long idZona) throws Exception {
        return admin(post("/api/casillero"), "{\"numero\":%d,\"idZona\":%d}".formatted(numero, idZona));
    }

    @Test
    void casilleroNuevoApareceLibreEnElMapaDelEstudiante() throws Exception {
        registrarCasillero(NUMERO, zona.getIdZona()).andExpect(status().isCreated());
        String fila = "$[?(@.numero == " + NUMERO + ")]";
        como(NombreRol.ESTUDIANTE, get("/api/casillero"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(fila + ".estado").value("LIBRE"))
                .andExpect(jsonPath(fila + ".zona").value("Zona de prueba"))
                .andExpect(jsonPath(fila + ".precioMensual").value(33.5));
    }

    @Test
    void rechazaNumeroRepetidoInvalidoOZonaInexistente() throws Exception {
        registrarCasillero(NUMERO, zona.getIdZona()).andExpect(status().isCreated());
        registrarCasillero(NUMERO, zona.getIdZona()).andExpect(status().isConflict());
        registrarCasillero(0, zona.getIdZona()).andExpect(status().isBadRequest());
        registrarCasillero(NUMERO + 1, -1L).andExpect(status().isNotFound());
    }

    @Test
    void bloqueoVencidoSeMuestraLibreYVigenteBloqueado() throws Exception {
        LocalDateTime ahora = LocalDateTime.now(clock);
        Long vencido = bloqueado(NUMERO, ahora.minusMinutes(1));
        Long vigente = bloqueado(NUMERO + 1, ahora.plusMinutes(5));
        como(NombreRol.ESTUDIANTE, get("/api/casillero/" + vencido)).andExpect(jsonPath("$.estado").value("LIBRE"));
        como(NombreRol.ESTUDIANTE, get("/api/casillero/" + vigente)).andExpect(jsonPath("$.estado").value("BLOQUEADO"));
    }

    private Long bloqueado(int numero, LocalDateTime hasta) {
        return casilleroRepository.save(CasilleroEntity.builder().numero(numero).zona(zona)
                .estado(EstadoCasillero.BLOQUEADO).bloqueadoHasta(hasta).build()).getIdCasillero();
    }

    @Test
    void adminCambiaPrecioYRechazaMontosInvalidos() throws Exception {
        String ruta = "/api/zona/" + zona.getIdZona();
        admin(patch(ruta), "{\"precioMensual\":45.50}").andExpect(status().isOk())
                .andExpect(jsonPath("$.precioMensual").value(45.5))
                .andExpect(jsonPath("$.nombre").value("Zona de prueba"));
        for (String precio : List.of("0", "-5", "10.555", "null")) {
            admin(patch(ruta), "{\"precioMensual\":" + precio + "}").andExpect(status().isBadRequest());
        }
    }

    @Test
    void adminCambiaMoraYCandado() throws Exception {
        admin(put("/api/configuracioncobro"), "{\"montoMora\":7.5,\"precioCandado\":22}").andExpect(status().isOk());
        como(NombreRol.ESTUDIANTE, get("/api/configuracioncobro"))
                .andExpect(jsonPath("$.montoMora").value(7.5))
                .andExpect(jsonPath("$.precioCandado").value(22));
        admin(put("/api/configuracioncobro"), "{\"montoMora\":-1,\"precioCandado\":22}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void metodoDesactivadoSoloLoVeElAdmin() throws Exception {
        Long id = metodoPagoRepository.save(MetodoPagoEntity.builder().nombre("Metodo de prueba").build()).getIdMetodoPago();
        admin(patch("/api/metodopago/" + id), "{\"activo\":false}").andExpect(status().isOk());
        como(NombreRol.ADMIN, get("/api/metodopago"))
                .andExpect(jsonPath("$[*].nombre", hasItem("Metodo de prueba")));
        como(NombreRol.ESTUDIANTE, get("/api/metodopago"))
                .andExpect(jsonPath("$[*].nombre", not(hasItem("Metodo de prueba"))));
    }

    @Test
    void estudianteNoPuedeModificar() throws Exception {
        for (var solicitud : List.of(post("/api/casillero"), post("/api/zona"), patch("/api/zona/" + zona.getIdZona()),
                put("/api/configuracioncobro"), patch("/api/metodopago/1"))) {
            como(NombreRol.ESTUDIANTE, solicitud.contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void seedDejaLosDatosIniciales() throws Exception {
        como(NombreRol.ADMIN, get("/api/zona"))
                .andExpect(jsonPath("$[*].nombre", hasItem("Céntrica")))
                .andExpect(jsonPath("$[*].nombre", hasItem("Intermedia")))
                .andExpect(jsonPath("$[*].nombre", hasItem("Lejana")));
        como(NombreRol.ADMIN, get("/api/metodopago"))
                .andExpect(jsonPath("$[*].nombre", hasItem("QR")))
                .andExpect(jsonPath("$[*].nombre", hasItem("Físico")));
    }
}
