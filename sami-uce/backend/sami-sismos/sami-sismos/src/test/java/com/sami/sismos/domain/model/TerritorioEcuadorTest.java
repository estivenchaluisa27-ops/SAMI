package com.sami.sismos.domain.model;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifica que el GeoJSON simplificado de Natural Earth se carga desde el
 * classpath y que la pertenencia territorial es continua (no una caja).
 */
class TerritorioEcuadorTest {

    @Test
    void elRecursoGeoJsonEstaEmpaquetado() throws Exception {
        try (InputStream entrada = getClass().getResourceAsStream("/ambito/ecuador.geojson")) {
            assertNotNull(entrada, "Debe existir ambito/ecuador.geojson en recursos");
            String json = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(json.contains("FeatureCollection"));
            assertTrue(json.contains("MultiPolygon"));
            assertTrue(json.contains("Ecuador"));
        }
    }

    @Test
    void contieneEcuadorContinentalYGalapagos() {
        assertTrue(TerritorioEcuador.contiene(-1.2, -78.5));  // Ambato
        assertTrue(TerritorioEcuador.contiene(-0.18, -78.47)); // Quito
        assertTrue(TerritorioEcuador.contiene(-2.2, -79.9));  // Guayaquil
        assertTrue(TerritorioEcuador.contiene(-0.6, -90.4));  // Isla Santa Cruz
        assertTrue(TerritorioEcuador.contiene(-0.8, -91.0));  // Isla Isabela
    }

    @Test
    void rechazaPuntosFueraDelTerritorio() {
        assertFalse(TerritorioEcuador.contiene(-4.87, -78.72)); // Zumba, Peru
        assertFalse(TerritorioEcuador.contiene(0.92, -77.64));  // Ipiales, Colombia
        assertFalse(TerritorioEcuador.contiene(-4.0, -76.0));   // Selva peruana
        assertFalse(TerritorioEcuador.contiene(0.0, -90.0));    // Oceano entre islas
        assertFalse(TerritorioEcuador.contiene(31.0, -99.0));   // Texas
        assertFalse(TerritorioEcuador.contiene(36.5, -120.0));  // California
        assertFalse(TerritorioEcuador.contiene(61.0, -150.0));  // Alaska
    }
}
