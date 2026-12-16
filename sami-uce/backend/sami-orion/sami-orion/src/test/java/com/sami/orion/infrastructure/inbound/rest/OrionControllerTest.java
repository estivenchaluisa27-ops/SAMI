package com.sami.orion.infrastructure.inbound.rest;

import com.sami.orion.domain.model.ConsultaSismos;
import com.sami.orion.domain.model.SismoResumen;
import com.sami.orion.domain.port.ChatProviderPort;
import com.sami.orion.domain.port.SismosPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de contrato de ORION con Spring real y puertos simulados.
 * No se hace ninguna llamada de red: sami-sismos y el proveedor de IA son mocks.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OrionControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private LimitadorTasa limitador;

    @MockitoBean
    private SismosPort sismos;

    @MockitoBean
    private ChatProviderPort chat;

    @BeforeEach
    void preparar() {
        limitador.limpiar();
        when(chat.disponible()).thenReturn(false);
        when(sismos.consultar(any(), anyInt())).thenReturn(consultaConUnSismo());
    }

    @Test
    void respondeUnaConsultaDeDatosSinUsarLaIa() throws Exception {
        chat("""
                {"mensaje":"último sismo en Ecuador"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modo").value("datos"))
                .andExpect(jsonPath("$.respuesta", containsString("M6.4")))
                .andExpect(jsonPath("$.respuesta", containsString("Muisne, Ecuador")))
                .andExpect(jsonPath("$.fuentes[0]").value("USGS"))
                .andExpect(jsonPath("$.aviso", containsString("IGEPN")));
    }

    @Test
    void aceptaHistorialYAmbitoMundo() throws Exception {
        chat("""
                {
                  "mensaje":"sismo más fuerte de la semana en el mundo",
                  "ambito":"mundo",
                  "historial":[
                    {"rol":"usuario","contenido":"Hola"},
                    {"rol":"asistente","contenido":"Hola, soy ORION."}
                  ]
                }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modo").value("datos"))
                .andExpect(jsonPath("$.respuesta", containsString("Mundo")));
    }

    @Test
    void rechazaMensajeVacio() throws Exception {
        chat("""
                {"mensaje":"   "}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El mensaje es obligatorio"));
    }

    @Test
    void rechazaMensajeDeMasDe500Caracteres() throws Exception {
        chat("""
                {"mensaje":"%s"}
                """.formatted("x".repeat(501)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("500")));
    }

    @Test
    void rechazaMasDeSeisTurnosDeHistorial() throws Exception {
        StringBuilder historial = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if (i > 0) {
                historial.append(',');
            }
            historial.append("{\"rol\":\"usuario\",\"contenido\":\"turno ").append(i).append("\"}");
        }

        chat("""
                {"mensaje":"hola","historial":[%s]}
                """.formatted(historial))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("6")));
    }

    @Test
    void rechazaUnAmbitoDesconocido() throws Exception {
        chat("""
                {"mensaje":"ultimo sismo","ambito":"galapagos"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("ecuador o mundo")));
    }

    @Test
    void rechazaUnRolDeHistorialDesconocido() throws Exception {
        chat("""
                {"mensaje":"hola","historial":[{"rol":"sistema","contenido":"x"}]}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void elEstadoNoExponeLaClaveNiLaUrlDelProveedor() throws Exception {
        mvc.perform(get("/api/orion/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicio").value("sami-orion"))
                .andExpect(jsonPath("$.estado").value("ok"))
                .andExpect(jsonPath("$.modoIa").value("datos"))
                .andExpect(jsonPath("$.conversacionesGuardadas").value(false))
                .andExpect(jsonPath("$.apiKey").doesNotExist())
                .andExpect(jsonPath("$.baseUrl").doesNotExist());
    }

    @Test
    void limitaA20PeticionesPorMinuto() throws Exception {
        for (int i = 0; i < 20; i++) {
            chat("""
                    {"mensaje":"hola"}
                    """)
                    .andExpect(status().isOk());
        }

        chat("""
                {"mensaje":"hola"}
                """)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message", containsString("Demasiadas")));
    }

    @Test
    void cincoPeticionesSeguidasSiguenPermitidas() throws Exception {
        for (int i = 0; i < 5; i++) {
            chat("""
                    {"mensaje":"hola"}
                    """)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.modo").value("datos"));
        }
    }

    private ResultActions chat(String cuerpo) throws Exception {
        return mvc.perform(post("/api/orion/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    private static ConsultaSismos consultaConUnSismo() {
        SismoResumen sismo = new SismoResumen(
                "us-1", 6.4, "Muisne, Ecuador",
                Instant.parse("2026-12-15T17:30:00Z"), 12.0);
        Map<String, Long> conteo = new LinkedHashMap<>();
        conteo.put("rojo", 1L);
        conteo.put("naranja", 0L);
        conteo.put("verde", 0L);
        return new ConsultaSismos(List.of(sismo), conteo, "2026-12-15T18:00:00Z");
    }
}
