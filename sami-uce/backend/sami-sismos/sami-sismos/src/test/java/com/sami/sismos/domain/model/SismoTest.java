package com.sami.sismos.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pruebas del dominio puro: no levantan Spring, ni JPA, ni base de datos.
 */
class SismoTest {

    private Sismo sismo(double magnitud, Instant tiempo) {
        return new Sismo("us-test", magnitud, "Lugar de prueba", -0.2, -78.5, 10.0, tiempo);
    }

    @Test
    void clasificaLaMagnitudEnRojoNaranjaVerde() {
        Instant ahora = Instant.parse("2026-11-30T12:00:00Z");

        assertEquals("rojo", sismo(6.0, ahora).clase(ahora));
        assertEquals("rojo", sismo(7.4, ahora).clase(ahora));
        assertEquals("naranja", sismo(4.0, ahora).clase(ahora));
        assertEquals("naranja", sismo(5.9, ahora).clase(ahora));
        assertEquals("verde", sismo(3.9, ahora).clase(ahora));
        assertEquals("verde", sismo(0.0, ahora).clase(ahora));
    }

    @Test
    void calculaLaAntiguedadEnTresBuckets() {
        Instant ahora = Instant.parse("2026-11-30T12:00:00Z");

        assertEquals(0, sismo(4.5, ahora.minus(30, ChronoUnit.MINUTES)).bucketAntiguedad(ahora));
        assertEquals(1, sismo(4.5, ahora.minus(5, ChronoUnit.HOURS)).bucketAntiguedad(ahora));
        assertEquals(2, sismo(4.5, ahora.minus(2, ChronoUnit.DAYS)).bucketAntiguedad(ahora));
    }

    @Test
    void unSismoSinTiempoQuedaEnElBucketMasAntiguo() {
        Instant ahora = Instant.parse("2026-11-30T12:00:00Z");
        assertEquals(2, sismo(4.5, null).bucketAntiguedad(ahora));
    }
}
