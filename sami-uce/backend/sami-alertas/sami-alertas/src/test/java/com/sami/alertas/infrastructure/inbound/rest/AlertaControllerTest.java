package com.sami.alertas.infrastructure.inbound.rest;

import com.jayway.jsonpath.JsonPath;
import com.sami.alertas.infrastructure.outbound.persistence.AlertaJpaRepository;
import com.sami.alertas.infrastructure.outbound.persistence.ConfigAlertaJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de contrato REST con MockMvc y el contexto real de Spring.
 * Cubren configuracion de umbrales, programacion, envio y reintentos.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AlertaControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AlertaJpaRepository alertaJpa;

    @Autowired
    private ConfigAlertaJpaRepository configJpa;

    @BeforeEach
    void limpiarBase() {
        alertaJpa.deleteAll();
        configJpa.deleteAll();
    }

    private String programarAlerta(double magnitud) throws Exception {
        MvcResult resultado = mvc.perform(post("/api/alertas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sismoReferencia":"sismo-2026-11-30","magnitud":%s,"region":"Costa"}
                                """.formatted(magnitud)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.estado").value("PROGRAMADA"))
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    @Test
    void creaYListaConfiguracionesDeUmbral() throws Exception {
        mvc.perform(post("/api/alertas/config")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"umbralMagnitud":4.5,"region":"Costa","activo":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.umbralMagnitud").value(4.5))
                .andExpect(jsonPath("$.region").value("Costa"))
                .andExpect(jsonPath("$.activo").value(true));

        mvc.perform(get("/api/alertas/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void rechazaUnaConfiguracionConUmbralInvalido() throws Exception {
        mvc.perform(post("/api/alertas/config")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"umbralMagnitud":11.0,"region":"Costa","activo":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        mvc.perform(get("/api/alertas/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void programaUnaAlertaYLaExponeEnElHistorialYEnActivas() throws Exception {
        programarAlerta(6.4);

        mvc.perform(get("/api/alertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sismoReferencia").value("sismo-2026-11-30"))
                .andExpect(jsonPath("$[0].intentos").value(0));

        mvc.perform(get("/api/alertas/activas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void enviarUnaAlertaLaSacaDeActivasYNoPermiteReenviarla() throws Exception {
        String id = programarAlerta(6.4);

        mvc.perform(put("/api/alertas/{id}/enviar", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADA"))
                .andExpect(jsonPath("$.puedeReintentarse").value(false));

        mvc.perform(get("/api/alertas/activas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(put("/api/alertas/{id}/enviar", id))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void rechazaUnaAlertaConMagnitudFueraDeRango() throws Exception {
        mvc.perform(post("/api/alertas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sismoReferencia":"sismo-1","magnitud":15.0,"region":"Costa"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void rechazaUnCuerpoInvalidoConElCampoMessage() throws Exception {
        mvc.perform(post("/api/alertas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sismoReferencia":"","magnitud":6.0,"region":"Costa"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void unaAlertaInexistenteDevuelve404ConMessage() throws Exception {
        mvc.perform(put("/api/alertas/no-existe/enviar"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void exponeElEstadoDelServicio() throws Exception {
        mvc.perform(get("/api/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicio").value("sami-alertas"))
                .andExpect(jsonPath("$.puerto").value(8084))
                .andExpect(jsonPath("$.alertas").value(0));
    }
}
