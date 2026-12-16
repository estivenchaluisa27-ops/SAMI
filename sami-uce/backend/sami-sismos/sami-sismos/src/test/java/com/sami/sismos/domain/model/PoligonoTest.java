package com.sami.sismos.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del point-in-polygon en Java puro del dominio.
 */
class PoligonoTest {

    private static final double[][] CUADRADO = {
            {-79.0, 0.0},
            {-78.0, 0.0},
            {-78.0, 1.0},
            {-79.0, 1.0},
            {-79.0, 0.0}
    };

    @Test
    void contienePuntosInterioresYRechazaExteriores() {
        Poligono poligono = new Poligono(CUADRADO);

        assertTrue(poligono.contiene(0.5, -78.5));
        assertTrue(poligono.contiene(0.1, -78.9));
        assertFalse(poligono.contiene(1.5, -78.5));
        assertFalse(poligono.contiene(0.5, -77.5));
        assertFalse(poligono.contiene(-0.5, -78.5));
    }

    @Test
    void respetaLosHuecosDelPoligono() {
        double[][] hueco = {
                {-78.7, 0.3},
                {-78.3, 0.3},
                {-78.3, 0.7},
                {-78.7, 0.7},
                {-78.7, 0.3}
        };
        Poligono poligono = new Poligono(CUADRADO, java.util.List.<double[][]>of(hueco));

        assertFalse(poligono.contiene(0.5, -78.5));
        assertTrue(poligono.contiene(0.2, -78.5));
    }

    @Test
    void exigeAlMenosTresVertices() {
        assertThrows(IllegalArgumentException.class,
                () -> new Poligono(new double[][]{{0, 0}, {1, 1}}));
        assertThrows(IllegalArgumentException.class,
                () -> new Poligono(null));
    }
}
