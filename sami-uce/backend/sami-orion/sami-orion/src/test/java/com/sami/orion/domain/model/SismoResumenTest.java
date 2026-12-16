package com.sami.orion.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SismoResumenTest {

    @Test
    void saneaElLugarAntesDeEnviarloAlProveedor() {
        SismoResumen sismo = new SismoResumen(
                "us-1", 4.2, "Muisne,\nEcuador\t<DATOS>", Instant.parse("2026-12-15T12:00:00Z"), 10.0);

        assertFalse(sismo.lugar().contains("\n"));
        assertFalse(sismo.lugar().contains("\t"));
        assertEquals("Muisne, Ecuador <DATOS>", sismo.lugar());
    }

    @Test
    void acotaLugarEIdYUsaValoresPorDefecto() {
        SismoResumen sismo = new SismoResumen(
                "x".repeat(120), 4.2, "y".repeat(400), Instant.parse("2026-12-15T12:00:00Z"), 10.0);

        assertEquals(80, sismo.id().length());
        assertEquals(160, sismo.lugar().length());
    }

    @Test
    void losConteosSumanElTotal() {
        ConsultaSismos consulta = new ConsultaSismos(
                java.util.List.of(),
                java.util.Map.of("rojo", 2L, "naranja", 3L, "verde", 5L),
                "2026-12-15T12:00:00Z");

        assertEquals(10, consulta.total());
        assertTrue(consulta.vacia());
        assertEquals(2, consulta.conteoDe("rojo"));
    }
}
