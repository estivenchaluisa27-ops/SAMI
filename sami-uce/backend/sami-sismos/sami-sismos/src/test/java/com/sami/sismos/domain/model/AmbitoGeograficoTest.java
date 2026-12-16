package com.sami.sismos.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de la heuristica de ambito. No levantan Spring ni base de datos:
 * el ambito es una regla del dominio.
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
                sismo("10 km al sur de Muisne, Ecuador", 0.5, -80.0)));
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Near the coast of Ecuador", 0.0, -80.5)));
    }

    @Test
    void reconoceGalapagosConYAcentoSinAcento() {
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Galapagos Islands, Ecuador", -0.5, -90.5)));
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Islas Galápagos", -0.5, -90.5)));
    }

    @Test
    void reconoceEcuadorPorLaCajaGeografica() {
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Ubicacion no disponible", -1.2, -78.5)));
        assertTrue(AmbitoGeografico.ECUADOR.contiene(
                sismo("Oceano Pacifico", 0.0, -90.0)));
    }

    @Test
    void descartaPaisesVecinosAunqueLaCoordenadaRondeLaFrontera() {
        // Norte de Colombia, dentro de la caja continental ampliada.
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("15 km al noreste de Ipiales, Colombia", 1.0, -77.5)));
        // Sur del Peru, tambien dentro de la caja.
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("20 km al sur de Tumbes, Peru", -4.5, -80.5)));
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("Off the coast of Peru", -4.0, -81.0)));
    }

    @Test
    void unEventoLejanoSinTextoEcuatorianoNoPertenece() {
        assertFalse(AmbitoGeografico.ECUADOR.contiene(
                sismo("70 km al suroeste de Anchorage, Alaska", 61.0, -150.0)));
    }

    @Test
    void mundoContieneCualquierEvento() {
        assertTrue(AmbitoGeografico.MUNDO.contiene(
                sismo("70 km al suroeste de Anchorage, Alaska", 61.0, -150.0)));
        assertTrue(AmbitoGeografico.MUNDO.contiene(
                sismo("10 km al sur de Muisne, Ecuador", 0.5, -80.0)));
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
