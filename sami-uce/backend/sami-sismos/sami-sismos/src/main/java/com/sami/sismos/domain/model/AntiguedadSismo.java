package com.sami.sismos.domain.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Antiguedad del sismo para la opacidad del mapa (RN-21).
 * 0 = hasta 1 hora, 1 = hasta 24 horas, 2 = mas de 24 horas.
 */
public enum AntiguedadSismo {

    RECIENTE(0),
    DEL_DIA(1),
    ANTIGUA(2);

    private final int bucket;

    AntiguedadSismo(int bucket) {
        this.bucket = bucket;
    }

    public static AntiguedadSismo de(Instant tiempo, Instant ahora) {
        if (tiempo == null || ahora == null) {
            return ANTIGUA;
        }
        Duration edad = Duration.between(tiempo, ahora);
        if (edad.isNegative() || edad.compareTo(Duration.ofHours(1)) <= 0) {
            return RECIENTE;
        }
        if (edad.compareTo(Duration.ofHours(24)) <= 0) {
            return DEL_DIA;
        }
        return ANTIGUA;
    }

    public int bucket() {
        return bucket;
    }
}
