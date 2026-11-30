package com.sami.sismos.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas de los objetos de valor del contexto Monitoreo Sismico.
 * Cada invariante se protege en el propio objeto, no en el controlador.
 */
class SismoValueObjectsTest {

    @Test
    void laMagnitudRechazaValoresFueraDelRangoFisico() {
        assertThrows(IllegalArgumentException.class, () -> new Magnitud(10.1));
        assertThrows(IllegalArgumentException.class, () -> new Magnitud(-3.1));
        assertThrows(IllegalArgumentException.class, () -> new Magnitud(Double.NaN));
        assertEquals(6.0, new Magnitud(6.0).valor());
    }

    @Test
    void laCoordenadaRechazaLatitudesYLongitudesInvalidas() {
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(91.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(-91.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(0.0, 181.0));
        assertThrows(IllegalArgumentException.class, () -> new Coordenada(0.0, -181.0));
        assertEquals(-0.2, new Coordenada(-0.2, -78.5).latitud());
    }

    @Test
    void laProfundidadRechazaValoresFueraDelRango() {
        assertThrows(IllegalArgumentException.class, () -> new Profundidad(-11.0));
        assertThrows(IllegalArgumentException.class, () -> new Profundidad(801.0));
        assertEquals(10.0, new Profundidad(10.0).kilometros());
    }

    @Test
    void elLugarVacioUsaLaDescripcionPorDefecto() {
        assertEquals(Lugar.SIN_DESCRIPCION, new Lugar("   ").valor());
        assertEquals("Quito, Ecuador", new Lugar("  Quito, Ecuador  ").valor());
    }

    @Test
    void laClaseSeDerivaDeLaMagnitudYSePuedeLeerPorEtiqueta() {
        assertEquals(ClaseSismo.ROJO, ClaseSismo.de(new Magnitud(6.0)));
        assertEquals(ClaseSismo.NARANJA, ClaseSismo.de(new Magnitud(4.5)));
        assertEquals(ClaseSismo.VERDE, ClaseSismo.de(new Magnitud(3.9)));
        assertEquals(ClaseSismo.NARANJA, ClaseSismo.desdeEtiqueta("naranja"));
        assertThrows(IllegalArgumentException.class, () -> ClaseSismo.desdeEtiqueta("azul"));
    }

    @Test
    void elIdDelSismoNoPuedeQuedarVacio() {
        assertThrows(IllegalArgumentException.class, () -> new SismoId("  "));
        assertEquals("us-test", new SismoId(" us-test ").valor());
    }
}
