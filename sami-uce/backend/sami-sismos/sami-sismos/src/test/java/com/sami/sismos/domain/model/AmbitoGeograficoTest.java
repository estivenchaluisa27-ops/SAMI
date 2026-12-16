package com.sami.sismos.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la regla de ambito. No levantan Spring ni base de datos:
 * el ambito es una regla del dominio con poligono simplificado de Ecuador.
 */
class AmbitoGeograficoTest {

    private Sismo sismo(String lugar, double lat, double lng) {
        return Sismo.rehidratar(
                new SismoId("us-" + Math.abs((lugar + lat + lng).hashCode())),
                new Magnitud(4.5),
                new Lugar(lugar),
                new Coordenada(lat, lng),
                new Profundidad(10.0),
                Instant.parse("2026-12-15T12:00:00Z"));
    }

    @Test
    void reconoceEcuadorPorElTextoDelLugar() {
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Atacames, Ecuador", 0.87, -79.85)));
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Near coast of Ecuador", 0.0, -80.5)));
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Galapagos Islands region", -0.5, -90.5)));
    }

    @Test
    void reconoceGalapagosConYAcentoSinAcento() {
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Galapagos Islands, Ecuador", -0.5, -90.5)));
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Islas Galápagos", -0.5, -90.5)));
    }

    @Test
    void descartaPrimeroLosLugaresQueTerminanEnOtroPais() {
        // Zumba e Ipiales caen cerca o dentro del poligono, pero el lugar
        // termina en Peru o Colombia y no menciona Ecuador.
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("Zumba, Peru", -4.87, -78.72)));
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("Ipiales, Colombia", 0.92, -77.64)));
        // Norte de Colombia y sur del Peru, cerca de la frontera.
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("15 km al noreste de Ipiales, Colombia", 1.0, -77.5)));
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("20 km al sur de Tumbes, Peru", -4.5, -80.5)));
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("Off the coast of Peru", -4.0, -81.0)));
    }

    @Test
    void laSelvaPeruanaSinPaisNoPertenecePorPoligono() {
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("Selva peruana", -4.0, -76.0)));
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("Selva peruana", -5.5, -74.0)));
    }

    @Test
    void ecuadorContinentalSinPaisPertenecePorPoligono() {
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Ubicacion no disponible", -1.2, -78.5)));
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("20 km al noreste de Quito", -0.1, -78.4)));
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Cerca de la costa", -1.5, -78.0)));
        // Santa Cruz, Galapagos: el poligono del archipielago tambien cuenta.
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Isla Santa Cruz", -0.6, -90.4)));
    }

    @Test
    void estadosLejanosSinTextoEcuatorianoNoPertenecen() {
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("Texas", 31.0, -99.0)));
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("70 km al suroeste de Anchorage, Alaska", 61.0, -150.0)));
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("California", 36.5, -120.0)));
    }

    @Test
    void mundoContieneCualquierEvento() {
        assertTrue(AmbitoGeografico.MUNDO.contiene(
                sismo("70 km al suroeste de Anchorage, Alaska", 61.0, -150.0)));
        assertTrue(AmbitoGeografico.MUNDO.contiene(
                sismo("Atacames, Ecuador", 0.87, -79.85)));
    }

    @Test
    void leeLaEtiquetaSinDistinguirMayusculasYRechazaValoresDesconocidos() {
        assertEquals(AmbitoGeografico.ECUADOR, AmbitoGeografico.desde(" Ecuador "));
        assertEquals(AmbitoGeografico.MUNDO, AmbitoGeografico.desde("MUNDO"));
        assertEquals(AmbitoGeografico.MUNDO, AmbitoGeografico.desde(null));
        assertEquals(AmbitoGeografico.MUNDO, AmbitoGeografico.desde("  "));
        assertThrows(IllegalArgumentException.class,
                () -> AmbitoGeografico.desde("galapagos"));
    }

    @Test
    void porDefectoConservaElContratoHistoricoDelMundo() {
        assertEquals(AmbitoGeografico.MUNDO, AmbitoGeografico.POR_DEFECTO);
    }
}
