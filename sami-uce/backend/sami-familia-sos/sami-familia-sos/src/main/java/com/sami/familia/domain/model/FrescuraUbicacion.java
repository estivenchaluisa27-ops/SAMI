package com.sami.familia.domain.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Frescura de la ultima ubicacion compartida, derivada del Instant de
 * actualizacion. No se persiste: se calcula en cada consulta.
 * El frontend mapea RECIENTE a verde, DEL_DIA a ambar y ANTIGUA a gris.
 */
public enum FrescuraUbicacion {

    RECIENTE("verde", 0),
    DEL_DIA("ambar", 1),
    ANTIGUA("gris", 2);

    private static final Duration LIMITE_RECIENTE = Duration.ofMinutes(2);
    private static final Duration LIMITE_DEL_DIA = Duration.ofMinutes(10);

    private final String color;
    private final int bucket;

    FrescuraUbicacion(String color, int bucket) {
        this.color = color;
        this.bucket = bucket;
    }

    public static FrescuraUbicacion de(Instant ultimaActualizacion, Instant ahora) {
        if (ultimaActualizacion == null || ahora == null) {
            return ANTIGUA;
        }
        Duration edad = Duration.between(ultimaActualizacion, ahora);
        if (edad.isNegative() || edad.compareTo(LIMITE_RECIENTE) <= 0) {
            return RECIENTE;
        }
        if (edad.compareTo(LIMITE_DEL_DIA) <= 0) {
            return DEL_DIA;
        }
        return ANTIGUA;
    }

    public String color() {
        return color;
    }

    public int bucket() {
        return bucket;
    }
}
