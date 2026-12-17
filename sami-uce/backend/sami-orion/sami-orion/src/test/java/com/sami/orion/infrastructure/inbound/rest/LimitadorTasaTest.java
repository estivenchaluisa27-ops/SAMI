package com.sami.orion.infrastructure.inbound.rest;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimitadorTasaTest {

    private Instant ahora = Instant.parse("2026-12-15T18:00:00Z");

    private final Clock reloj = new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return ahora;
        }
    };

    @Test
    void permite20PeticionesPorMinutoPorIp() {
        LimitadorTasa limitador = new LimitadorTasa(reloj, LimitadorTasa.MAXIMO_POR_VENTANA);

        for (int i = 0; i < 20; i++) {
            assertTrue(limitador.permitir("10.0.0.1"), "La peticion " + (i + 1) + " debe permitirse");
        }
        assertFalse(limitador.permitir("10.0.0.1"));
    }

    @Test
    void laVentanaSeRenuevaAlPasarUnMinuto() {
        LimitadorTasa limitador = new LimitadorTasa(reloj, 2);

        assertTrue(limitador.permitir("ip"));
        assertTrue(limitador.permitir("ip"));
        assertFalse(limitador.permitir("ip"));

        ahora = ahora.plusSeconds(61);

        assertTrue(limitador.permitir("ip"));
    }

    @Test
    void cadaIpTieneSuPropioContador() {
        LimitadorTasa limitador = new LimitadorTasa(reloj, 1);

        assertTrue(limitador.permitir("ip-a"));
        assertFalse(limitador.permitir("ip-a"));
        assertTrue(limitador.permitir("ip-b"));
    }

    @Test
    void unaIpDesconocidaTambienSeLimita() {
        LimitadorTasa limitador = new LimitadorTasa(reloj, 1);

        assertTrue(limitador.permitir(null));
        assertFalse(limitador.permitir("  "));
    }

    @Test
    void limpiarLiberaElEstado() {
        LimitadorTasa limitador = new LimitadorTasa(reloj, 1);

        assertTrue(limitador.permitir("ip"));
        assertFalse(limitador.permitir("ip"));
        limitador.limpiar();
        assertTrue(limitador.permitir("ip"));
    }
}
