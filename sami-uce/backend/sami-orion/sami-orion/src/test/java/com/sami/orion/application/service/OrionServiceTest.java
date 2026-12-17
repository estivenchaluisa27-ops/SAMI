package com.sami.orion.application.service;

import com.sami.orion.domain.exception.ProveedorIaException;
import com.sami.orion.domain.exception.SismosNoDisponiblesException;
import com.sami.orion.domain.model.AmbitoConsulta;
import com.sami.orion.domain.model.Avisos;
import com.sami.orion.domain.model.ConsultaSismos;
import com.sami.orion.domain.model.FragmentoConocimiento;
import com.sami.orion.domain.model.ModoRespuesta;
import com.sami.orion.domain.model.RespuestaOrion;
import com.sami.orion.domain.model.SismoResumen;
import com.sami.orion.domain.model.TurnoChat;
import com.sami.orion.domain.port.ChatProviderPort;
import com.sami.orion.domain.port.ConocimientoPort;
import com.sami.orion.domain.port.SismosPort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrionServiceTest {

    private static final Instant AHORA = Instant.parse("2026-12-15T18:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneOffset.UTC);

    private final SismoResumen reciente = new SismoResumen(
            "ec-1", 6.4, "Muisne, Ecuador", AHORA.minusSeconds(1800), 12.0);
    private final SismoResumen antiguo = new SismoResumen(
            "ec-2", 3.1, "Quito, Ecuador", AHORA.minusSeconds(3 * 86400L), 8.0);

    @Test
    void respondeElUltimoSismoConDatosVerificables() {
        OrionService servicio = servicio(List.of(reciente, antiguo), new ChatFijo(true, "no deberia usarse"));

        RespuestaOrion respuesta = servicio.responder(
                "¿Cuál fue el último sismo en Ecuador?", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(ModoRespuesta.DATOS, respuesta.modo());
        assertTrue(respuesta.respuesta().contains("M6.4"));
        assertTrue(respuesta.respuesta().contains("Muisne, Ecuador"));
        assertTrue(respuesta.respuesta().contains("USGS"));
        assertEquals(List.of(Avisos.FUENTE_USGS), respuesta.fuentes());
    }

    @Test
    void sinSismosDevuelveElTextoExactoDeEcuador() {
        OrionService servicio = servicio(List.of(), new ChatFijo(true, "no deberia usarse"));

        RespuestaOrion respuesta = servicio.responder(
                "último sismo en Ecuador", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(Avisos.SIN_SISMOS_ECUADOR, respuesta.respuesta());
        assertEquals(ModoRespuesta.DATOS, respuesta.modo());
    }

    @Test
    void usaLaIaCuandoElProveedorEstaDisponible() {
        ChatFijo chat = new ChatFijo(true, "Porque las placas se mueven lentamente.");
        OrionService servicio = servicio(List.of(reciente), chat);

        RespuestaOrion respuesta = servicio.responder(
                "¿Por qué tiembla en Ecuador?", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(ModoRespuesta.IA, respuesta.modo());
        assertEquals("Porque las placas se mueven lentamente.", respuesta.respuesta());
        assertTrue(chat.recibioContexto, "El proveedor debe recibir el bloque <DATOS>");
        assertTrue(chat.contexto.contains("<DATOS>"));
    }

    @Test
    void degradaADatosCuandoLaIaFalla() {
        ChatFijo chat = new ChatFijo(true, null);
        chat.falla = true;
        OrionService servicio = servicio(List.of(reciente), chat);

        RespuestaOrion respuesta = servicio.responder(
                "¿Por qué tiembla en Ecuador?", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(ModoRespuesta.DATOS, respuesta.modo());
        assertTrue(respuesta.respuesta().contains("resumen con datos en vivo"));
        assertTrue(respuesta.respuesta().contains("M6.4"));
        assertTrue(respuesta.respuesta().contains("USGS"));
    }

    @Test
    void sinClaveConfiguradaRespondeConDatosYNoLlamaAlProveedor() {
        ChatFijo chat = new ChatFijo(false, "no deberia usarse");
        OrionService servicio = servicio(List.of(reciente), chat);

        RespuestaOrion respuesta = servicio.responder(
                "¿Qué significa magnitud?", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(ModoRespuesta.DATOS, respuesta.modo());
        assertFalse(chat.fueLlamado);
        assertTrue(respuesta.respuesta().contains("No hay una clave de IA configurada"));
    }

    @Test
    void respondeConteosSobreTodoElAmbito() {
        OrionService servicio = servicio(List.of(reciente, antiguo), new ChatFijo(true, "x"));

        RespuestaOrion respuesta = servicio.responder(
                "¿Cuántos sismos hubo en Ecuador?", List.of(), AmbitoConsulta.ECUADOR);

        assertTrue(respuesta.respuesta().contains("2 sismos en Ecuador"));
        assertTrue(respuesta.respuesta().contains("1 de magnitud roja"));
        assertTrue(respuesta.respuesta().contains("1 verde"));
    }

    @Test
    void elMasFuerteDeHoyIgnoraEventosDeDiasAnteriores() {
        SismoResumen viejoFuerte = new SismoResumen(
                "m-1", 7.9, "Oceano Pacifico", AHORA.minusSeconds(3 * 86400L), 30.0);
        SismoResumen hoy = new SismoResumen(
                "m-2", 5.2, "Japon", AHORA.minusSeconds(3600), 20.0);
        OrionService servicio = servicioMundo(List.of(viejoFuerte, hoy), new ChatFijo(true, "x"));

        RespuestaOrion respuesta = servicio.responder(
                "Sismo más fuerte de hoy en el mundo", List.of(), AmbitoConsulta.MUNDO);

        assertTrue(respuesta.respuesta().contains("M5.2"));
        assertTrue(respuesta.respuesta().contains("Japon"));
    }

    @Test
    void rechazaMensajesVaciosOMayoresA500() {
        OrionService servicio = servicio(List.of(reciente), new ChatFijo(true, "x"));

        assertThrows(IllegalArgumentException.class,
                () -> servicio.responder("   ", List.of(), AmbitoConsulta.ECUADOR));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.responder("x".repeat(501), List.of(), AmbitoConsulta.ECUADOR));
    }

    @Test
    void siSismosNoRespondeDevuelveUnMensajeAmable() {
        SismosCaidos caidos = new SismosCaidos();
        OrionService servicio = new OrionService(
                caidos, new ChatFijo(true, "x"), new IntentRouter(),
                new ConstructorContexto(caidos), RELOJ);

        RespuestaOrion respuesta = servicio.responder(
                "último sismo en Ecuador", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(ModoRespuesta.DATOS, respuesta.modo());
        assertEquals(Avisos.SIN_DATOS, respuesta.respuesta());
    }

    @Test
    void unConsejoNuncaDependeDeLaIa() {
        ChatFijo chat = new ChatFijo(true, "no deberia usarse");
        OrionService servicio = servicio(List.of(), chat);

        RespuestaOrion respuesta = servicio.responder(
                "¿Qué hago durante un sismo?", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(ModoRespuesta.DATOS, respuesta.modo());
        assertFalse(chat.fueLlamado);
        assertTrue(respuesta.respuesta().contains("911"));
        assertTrue(respuesta.respuesta().contains("IGEPN"));
    }

    @Test
    void incluyeElBloqueConocimientoParaPreguntasDeColores() {
        ChatFijo chat = new ChatFijo(true, "Según Ayuda de SAMI (Fuente: SAMI), el rojo es M >= 6.0.");
        OrionService servicio = servicioConBase(chat);

        RespuestaOrion respuesta = servicio.responder(
                "¿De qué color son los sismos?", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(ModoRespuesta.IA, respuesta.modo());
        assertTrue(chat.fueLlamado);
        assertTrue(chat.contexto.contains("<DATOS>"));
        assertTrue(chat.contexto.contains("<CONOCIMIENTO>"));
        assertTrue(chat.contexto.contains("Ayuda de SAMI"));
        assertTrue(chat.contexto.contains("Fuente: SAMI"));
        assertTrue(chat.contexto.contains("ayuda-sami.md"));
        assertTrue(chat.contexto.contains("Colores y magnitud"));
    }

    @Test
    void incluyeEmergenciasPendienteParaRutasDeEvacuacion() {
        ChatFijo chat = new ChatFijo(true, "No tengo información verificada sobre eso.");
        OrionService servicio = servicioConBase(chat);

        servicio.responder("¿Cuáles son las rutas de evacuación?", List.of(), AmbitoConsulta.ECUADOR);

        assertTrue(chat.fueLlamado);
        assertTrue(chat.contexto.contains("<CONOCIMIENTO>"));
        assertTrue(chat.contexto.contains("Emergencias en SAMI"));
        assertTrue(chat.contexto.contains("emergencias-pendiente.md"));
        assertTrue(chat.contexto.contains("No tengo información verificada sobre eso."));
    }

    @Test
    void sinConocimientoRelevanteRespondeLaFraseExactaSinLlamarIa() {
        ChatFijo chat = new ChatFijo(true, "no deberia usarse");
        OrionService servicio = servicioConBase(chat);

        RespuestaOrion respuesta = servicio.responder(
                "¿Cuál es la capital de Francia?", List.of(), AmbitoConsulta.ECUADOR);

        assertEquals(OrionService.SIN_CONOCIMIENTO, respuesta.respuesta());
        assertEquals(ModoRespuesta.DATOS, respuesta.modo());
        assertFalse(chat.fueLlamado);
    }

    private OrionService servicioConBase(ChatProviderPort chat) {
        SismosFijo sismos = new SismosFijo(List.of(reciente, antiguo));
        ConocimientoPort base = () -> List.of(
                new FragmentoConocimiento(
                        "ayuda-sami.md", "Ayuda de SAMI", "SAMI",
                        "https://github.com/estivenchaluisa27-ops/SAMI", "2026-12-16",
                        "Colores y magnitud",
                        "En el mapa de SAMI, cada sismo se dibuja como un punto de color según su magnitud. "
                                + "El rojo corresponde a sismos de magnitud mayor o igual a 6.0. "
                                + "El naranja agrupa magnitudes entre 4.0 y 5.9. El verde reúne magnitudes menores a 4.0."),
                new FragmentoConocimiento(
                        "emergencias-pendiente.md", "Emergencias en SAMI", "SAMI",
                        "https://github.com/estivenchaluisa27-ops/SAMI", "2026-12-16",
                        "Rutas de evacuación y zonas seguras",
                        "La sección Emergencias de SAMI aparece como Próximamente y todavía no ofrece "
                                + "rutas de evacuación ni zonas seguras. No tengo información verificada sobre eso. "
                                + "En una emergencia llama al 911 y sigue las indicaciones del IGEPN."));
        return new OrionService(sismos, chat, new IntentRouter(),
                new ConstructorContexto(sismos, RELOJ), base, RELOJ);
    }

    private OrionService servicio(List<SismoResumen> ecuador, ChatProviderPort chat) {
        return servicioMundo(ecuador, chat);
    }

    private OrionService servicioMundo(List<SismoResumen> mundo, ChatProviderPort chat) {
        SismosFijo sismos = new SismosFijo(mundo);
        return new OrionService(sismos, chat, new IntentRouter(),
                new ConstructorContexto(sismos, RELOJ), RELOJ);
    }

    /** Sirve la misma lista para cualquier ámbito; aplica `limite` al final. */
    private static final class SismosFijo implements SismosPort {

        private final List<SismoResumen> sismos;

        private SismosFijo(List<SismoResumen> sismos) {
            this.sismos = new ArrayList<>(sismos);
            this.sismos.sort(Comparator.comparing(SismoResumen::tiempo).reversed());
        }

        @Override
        public ConsultaSismos consultar(AmbitoConsulta ambito, int limite) {
            List<SismoResumen> lista = limite > 0 && limite < sismos.size()
                    ? sismos.subList(0, limite)
                    : sismos;
            Map<String, Long> conteo = new LinkedHashMap<>();
            conteo.put("rojo", sismos.stream().filter(s -> s.magnitud() >= 6.0).count());
            conteo.put("naranja", sismos.stream()
                    .filter(s -> s.magnitud() >= 4.0 && s.magnitud() < 6.0).count());
            conteo.put("verde", sismos.stream().filter(s -> s.magnitud() < 4.0).count());
            return new ConsultaSismos(lista, conteo, "2026-12-15T18:00:00Z");
        }
    }

    private static final class SismosCaidos implements SismosPort {

        @Override
        public ConsultaSismos consultar(AmbitoConsulta ambito, int limite) {
            throw new SismosNoDisponiblesException("sin conexion");
        }
    }

    private static final class ChatFijo implements ChatProviderPort {

        private final boolean disponible;
        private final String respuesta;
        private boolean falla;
        private boolean fueLlamado;
        private boolean recibioContexto;
        private String contexto = "";

        private ChatFijo(boolean disponible, String respuesta) {
            this.disponible = disponible;
            this.respuesta = respuesta;
        }

        @Override
        public boolean disponible() {
            return disponible;
        }

        @Override
        public String responder(String contexto, List<TurnoChat> historial, String pregunta) {
            this.fueLlamado = true;
            this.recibioContexto = true;
            this.contexto = contexto;
            if (falla) {
                throw new ProveedorIaException("timeout");
            }
            return respuesta;
        }
    }
}
