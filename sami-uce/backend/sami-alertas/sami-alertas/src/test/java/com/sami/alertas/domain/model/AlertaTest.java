package com.sami.alertas.domain.model;

import com.sami.alertas.domain.event.AlertaEnviada;
import com.sami.alertas.domain.event.AlertaFallida;
import com.sami.alertas.domain.event.AlertaProgramada;
import com.sami.alertas.domain.exception.EstadoAlertaInvalidoException;
import com.sami.alertas.domain.exception.MaximoReintentosExcedidoException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del agregado Alerta: no levantan Spring, ni JPA, ni base de datos.
 */
class AlertaTest {

    private static final Instant PROGRAMADA = Instant.parse("2026-11-30T12:00:00Z");

    private Alerta alerta() {
        return Alerta.registrar(
                new AlertaId("alerta-1"),
                "sismo-2026-11-30",
                6.4,
                "Costa",
                PROGRAMADA
        );
    }

    @Test
    void registrarGeneraAlertaProgramadaYEstadoInicial() {
        Alerta alerta = alerta();

        assertEquals(EstadoAlerta.PROGRAMADA, alerta.getEstado());
        assertEquals(0, alerta.getIntentos());
        assertEquals("sismo-2026-11-30", alerta.getSismoReferencia());
        assertEquals(6.4, alerta.getMagnitud());
        assertEquals("Costa", alerta.getRegion());
        assertEquals(1, alerta.eventosDominio().size());
        assertInstanceOf(AlertaProgramada.class, alerta.eventosDominio().get(0));
    }

    @Test
    void rehidratarNoGeneraEventos() {
        Alerta alerta = Alerta.rehidratar(
                new AlertaId("alerta-1"),
                "sismo-2026-11-30",
                6.4,
                "Costa",
                PROGRAMADA,
                EstadoAlerta.PROGRAMADA,
                0
        );

        assertTrue(alerta.eventosDominio().isEmpty());
        assertEquals(EstadoAlerta.PROGRAMADA, alerta.getEstado());
    }

    @Test
    void marcarEnviadaCambiaEstadoYGeneraAlertaEnviada() {
        Alerta alerta = alerta();
        alerta.limpiarEventos();

        alerta.marcarEnviada();

        assertEquals(EstadoAlerta.ENVIADA, alerta.getEstado());
        assertEquals(1, alerta.eventosDominio().size());
        assertInstanceOf(AlertaEnviada.class, alerta.eventosDominio().get(0));
        assertFalse(alerta.puedeReintentarse());
    }

    @Test
    void unaAlertaEnviadaNoSePuedeVolverAEnviar() {
        Alerta alerta = alerta();
        alerta.marcarEnviada();

        assertThrows(EstadoAlertaInvalidoException.class, alerta::marcarEnviada);
    }

    @Test
    void marcarFallidaIncrementaIntentosYGeneraAlertaFallida() {
        Alerta alerta = alerta();
        alerta.limpiarEventos();

        alerta.marcarFallida();

        assertEquals(EstadoAlerta.FALLIDA, alerta.getEstado());
        assertEquals(1, alerta.getIntentos());
        assertEquals(1, alerta.eventosDominio().size());
        assertInstanceOf(AlertaFallida.class, alerta.eventosDominio().get(0));
        assertTrue(alerta.puedeReintentarse());
    }

    @Test
    void admiteComoMaximoTresReintentos() {
        Alerta alerta = alerta();
        alerta.marcarFallida();
        alerta.marcarFallida();
        alerta.marcarFallida();

        assertEquals(Alerta.MAXIMO_REINTENTOS, alerta.getIntentos());
        assertFalse(alerta.puedeReintentarse());
        assertThrows(MaximoReintentosExcedidoException.class, alerta::marcarFallida);
    }

    @Test
    void unaAlertaEnviadaNoPuedeMarcarseFallida() {
        Alerta alerta = alerta();
        alerta.marcarEnviada();

        assertThrows(EstadoAlertaInvalidoException.class, alerta::marcarFallida);
        assertEquals(0, alerta.getIntentos());
    }

    @Test
    void rechazaMagnitudesFueraDelRangoSismico() {
        assertThrows(IllegalArgumentException.class, () -> Alerta.registrar(
                new AlertaId("a"), "sismo", -0.1, "Costa", PROGRAMADA));
        assertThrows(IllegalArgumentException.class, () -> Alerta.registrar(
                new AlertaId("a"), "sismo", 10.1, "Costa", PROGRAMADA));
        assertThrows(IllegalArgumentException.class, () -> Alerta.registrar(
                new AlertaId("a"), "sismo", Double.NaN, "Costa", PROGRAMADA));
    }

    @Test
    void rechazaReferenciasInvalidasYNormalizaLaRegion() {
        assertThrows(IllegalArgumentException.class, () -> Alerta.registrar(
                new AlertaId("a"), " ", 5.0, "Costa", PROGRAMADA));
        assertThrows(IllegalArgumentException.class, () -> Alerta.registrar(
                new AlertaId("a"), "x".repeat(101), 5.0, "Costa", PROGRAMADA));

        Alerta sinRegion = Alerta.registrar(
                new AlertaId("a"), "sismo", 5.0, "  ", PROGRAMADA);
        assertEquals(Alerta.REGION_NACIONAL, sinRegion.getRegion());

        Alerta conRegion = Alerta.registrar(
                new AlertaId("a"), " sismo ", 5.0, "  Sierra  ", PROGRAMADA);
        assertEquals("sismo", conRegion.getSismoReferencia());
        assertEquals("Sierra", conRegion.getRegion());
    }

    @Test
    void elAgregadoNoExponeSettersYLosEventosSonCopiasInmutables() {
        Alerta alerta = alerta();

        boolean tieneSetters = Arrays.stream(Alerta.class.getMethods())
                .anyMatch(metodo -> metodo.getName().startsWith("set"));
        assertFalse(tieneSetters, "El agregado no debe exponer setters");

        assertThrows(UnsupportedOperationException.class,
                () -> alerta.eventosDominio().clear());
    }
}
