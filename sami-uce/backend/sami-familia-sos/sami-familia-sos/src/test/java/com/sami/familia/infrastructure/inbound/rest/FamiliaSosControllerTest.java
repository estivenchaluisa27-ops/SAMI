package com.sami.familia.infrastructure.inbound.rest;

import com.jayway.jsonpath.JsonPath;
import com.sami.familia.infrastructure.outbound.persistence.FamiliaJpaRepository;
import com.sami.familia.infrastructure.outbound.persistence.SosJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de contrato REST con MockMvc y el contexto real de Spring.
 * Cubren familia, consentimiento LOPDP, ubicacion y el flujo anti-disparo
 * del SOS.
 */
@SpringBootTest
@AutoConfigureMockMvc
class FamiliaSosControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private FamiliaJpaRepository familiaJpa;

    @Autowired
    private SosJpaRepository sosJpa;

    @BeforeEach
    void limpiarBase() {
        sosJpa.deleteAll();
        familiaJpa.deleteAll();
    }

    private String crearFamilia() throws Exception {
        MvcResult resultado = mvc.perform(post("/api/familias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Los Perez","propietario":"ana@sami.test"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.nombre").value("Los Perez"))
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private String agregarMiembro(String familiaId, String nombre, String email, boolean otorgado)
            throws Exception {
        MvcResult resultado = mvc.perform(post("/api/familias/{id}/miembros", familiaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s","email":"%s","otorgado":%s}
                                """.formatted(nombre, email, otorgado)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
    }

    private String activarSos(String familiaId) throws Exception {
        MvcResult resultado = mvc.perform(post("/api/sos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"familiaId":"%s","ciudadano":"ciudadano@sami.test",
                                 "latitud":-0.2,"longitud":-78.5,"prioridad":"alta"}
                                """.formatted(familiaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_CONFIRMACION"))
                .andExpect(jsonPath("$.tokenConfirmacion").exists())
                .andReturn();
        return resultado.getResponse().getContentAsString();
    }

    @Test
    void creaYConsultaUnaFamilia() throws Exception {
        String id = crearFamilia();

        mvc.perform(get("/api/familias/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.totalMiembros").value(0))
                .andExpect(jsonPath("$.propietario").value("ana@sami.test"));

        mvc.perform(get("/api/familias/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void rechazaUnCuerpoInvalidoConElCampoMessage() throws Exception {
        mvc.perform(post("/api/familias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","propietario":"sin-arroba"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void agregaMiembrosYPeroRechazaElCuarto() throws Exception {
        String familiaId = crearFamilia();

        agregarMiembro(familiaId, "Mama", "mama@sami.test", true);
        agregarMiembro(familiaId, "Papa", "papa@sami.test", true);
        agregarMiembro(familiaId, "Hermano", "hermano@sami.test", true);

        mvc.perform(post("/api/familias/{id}/miembros", familiaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Abuela","email":"abuela@sami.test","otorgado":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        mvc.perform(get("/api/familias/{id}", familiaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMiembros").value(3));
    }

    @Test
    void eliminaUnMiembroConNoContent() throws Exception {
        String familiaId = crearFamilia();
        String miembroId = agregarMiembro(familiaId, "Mama", "mama@sami.test", true);

        mvc.perform(delete("/api/familias/{id}/miembros/{miembroId}", familiaId, miembroId))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/familias/{id}", familiaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMiembros").value(0));
    }

    @Test
    void revocaElConsentimientoLopdp() throws Exception {
        String familiaId = crearFamilia();
        String miembroId = agregarMiembro(familiaId, "Mama", "mama@sami.test", true);

        mvc.perform(patch("/api/familias/{id}/miembros/{miembroId}/consentimiento",
                        familiaId, miembroId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"otorgado":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentimientoOtorgado").value(false));
    }

    @Test
    void actualizaLaUbicacionYDevuelveFrescuraReciente() throws Exception {
        String familiaId = crearFamilia();
        String miembroId = agregarMiembro(familiaId, "Mama", "mama@sami.test", true);

        mvc.perform(put("/api/familias/{id}/miembros/{miembroId}/ubicacion", familiaId, miembroId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"latitud":-0.2,"longitud":-78.5}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitud").value(-0.2))
                .andExpect(jsonPath("$.longitud").value(-78.5))
                .andExpect(jsonPath("$.frescura").value("RECIENTE"))
                .andExpect(jsonPath("$.colorFrescura").value("verde"));
    }

    @Test
    void elFlujoAntiDisparoNotificaSoloTrasConfirmarYPermiteElRescate() throws Exception {
        String familiaId = crearFamilia();
        agregarMiembro(familiaId, "Mama", "mama@sami.test", true);
        agregarMiembro(familiaId, "Hermano", "hermano@sami.test", false);

        String cuerpoSos = activarSos(familiaId);
        String sosId = JsonPath.read(cuerpoSos, "$.id");
        String token = JsonPath.read(cuerpoSos, "$.tokenConfirmacion");

        mvc.perform(get("/api/sos/activos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mvc.perform(post("/api/sos/{id}/confirmar", sosId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tokenConfirmacion":"000000"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        mvc.perform(post("/api/sos/{id}/confirmar", sosId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tokenConfirmacion":"%s"}
                                """.formatted(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        mvc.perform(get("/api/sos/activos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mvc.perform(put("/api/sos/{id}/tomar", sosId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rescatistaId":"rescatista-7"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"))
                .andExpect(jsonPath("$.rescatistaId").value("rescatista-7"));

        mvc.perform(put("/api/sos/{id}/cerrar", sosId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ATENDIDO"));

        mvc.perform(put("/api/sos/{id}/cancelar", sosId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void cancelarUnSosConfirmado() throws Exception {
        String familiaId = crearFamilia();
        String cuerpoSos = activarSos(familiaId);
        String sosId = JsonPath.read(cuerpoSos, "$.id");
        String token = JsonPath.read(cuerpoSos, "$.tokenConfirmacion");

        mvc.perform(post("/api/sos/{id}/confirmar", sosId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tokenConfirmacion":"%s"}
                                """.formatted(token)))
                .andExpect(status().isOk());

        mvc.perform(put("/api/sos/{id}/cancelar", sosId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));
    }

    @Test
    void consultaElDetalleYElEstadoDelServicio() throws Exception {
        String familiaId = crearFamilia();
        String cuerpoSos = activarSos(familiaId);
        String sosId = JsonPath.read(cuerpoSos, "$.id");

        mvc.perform(get("/api/sos/{id}", sosId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.familiaId").value(familiaId));

        mvc.perform(get("/api/sos/no-existe"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicio").value("sami-familia-sos"))
                .andExpect(jsonPath("$.puerto").value(8083));
    }
}
