package com.sami.alertas.domain.model;

import com.sami.alertas.domain.exception.UmbralInvalidoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del agregado ConfigAlerta: el umbral y la region se protegen en el
 * dominio, no en el controlador.
 */
class ConfigAlertaTest {

    @Test
    void crearGeneraIdentidadYUmbralValido() {
        ConfigAlerta configuracion = ConfigAlerta.crear(4.5, "Costa", true);

        assertEquals(4.5, configuracion.getUmbralMagnitud());
        assertEquals("Costa", configuracion.getRegion());
        assertTrue(configuracion.isActivo());
        assertTrue(configuracion.getId().valor().length() > 0);
    }

    @Test
    void rechazaUmbralesFueraDeRango() {
        assertThrows(UmbralInvalidoException.class,
                () -> ConfigAlerta.crear(-0.1, "Costa", true));
        assertThrows(UmbralInvalidoException.class,
                () -> ConfigAlerta.crear(10.1, "Costa", true));
        assertThrows(UmbralInvalidoException.class,
                () -> ConfigAlerta.crear(Double.NaN, "Costa", true));
    }

    @Test
    void unaRegionVaciaUsaLaRegionNacional() {
        assertEquals(ConfigAlerta.REGION_NACIONAL,
                ConfigAlerta.crear(5.0, "  ", true).getRegion());
        assertEquals("Sierra",
                ConfigAlerta.crear(5.0, "  Sierra ", true).getRegion());
        assertThrows(IllegalArgumentException.class,
                () -> ConfigAlerta.crear(5.0, "x".repeat(101), true));
    }

    @Test
    void activarYDesactivarNoPierdenElUmbral() {
        ConfigAlerta configuracion = ConfigAlerta.crear(5.0, "Costa", false);

        configuracion.activar();
        assertTrue(configuracion.isActivo());
        assertEquals(5.0, configuracion.getUmbralMagnitud());

        configuracion.desactivar();
        assertFalse(configuracion.isActivo());
    }

    @Test
    void correspondeCuandoLaMagnitudAlcanzaElUmbral() {
        ConfigAlerta configuracion = ConfigAlerta.crear(4.5, "Costa", true);

        assertFalse(configuracion.corresponde(4.49));
        assertTrue(configuracion.corresponde(4.5));
        assertTrue(configuracion.corresponde(7.2));
        assertFalse(configuracion.corresponde(Double.NaN));
    }

    @Test
    void soloAplicaSiEstaActivaYAlcanzaElUmbral() {
        ConfigAlerta activa = ConfigAlerta.crear(4.5, "Costa", true);
        ConfigAlerta inactiva = ConfigAlerta.crear(4.5, "Costa", false);

        assertTrue(activa.aplicaA(5.0));
        assertFalse(activa.aplicaA(3.0));
        assertFalse(inactiva.aplicaA(9.0));
    }

    @Test
    void rehidratarConservaTodosLosDatos() {
        ConfigAlerta configuracion = ConfigAlerta.rehidratar(
                new ConfigAlertaId("config-1"), 6.0, "Sierra", false);

        assertEquals("config-1", configuracion.getId().valor());
        assertEquals(6.0, configuracion.getUmbralMagnitud());
        assertEquals("Sierra", configuracion.getRegion());
        assertFalse(configuracion.isActivo());
    }
}
