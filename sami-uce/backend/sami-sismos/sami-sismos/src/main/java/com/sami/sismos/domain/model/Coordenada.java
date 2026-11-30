package com.sami.sismos.domain.model;

/**
 * Objeto de valor: ubicacion geografica del sismo (latitud, longitud).
 * Protege los limites del planeta.
 */
public record Coordenada(double latitud, double longitud) {

    public Coordenada {
        if (!Double.isFinite(latitud) || latitud < -90.0 || latitud > 90.0) {
            throw new IllegalArgumentException("La latitud debe estar entre -90 y 90");
        }
        if (!Double.isFinite(longitud) || longitud < -180.0 || longitud > 180.0) {
            throw new IllegalArgumentException("La longitud debe estar entre -180 y 180");
        }
    }
}
