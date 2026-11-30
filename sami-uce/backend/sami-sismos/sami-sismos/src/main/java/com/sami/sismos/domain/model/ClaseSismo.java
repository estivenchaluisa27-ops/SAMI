package com.sami.sismos.domain.model;

/**
 * Clase visual del sismo derivada de la magnitud (RN-08). No se persiste:
 * es una regla del dominio y se calcula en cada consulta.
 */
public enum ClaseSismo {

    ROJO("rojo"),
    NARANJA("naranja"),
    VERDE("verde");

    private final String etiqueta;

    ClaseSismo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public static ClaseSismo de(Magnitud magnitud) {
        if (magnitud.alMenos(6.0)) {
            return ROJO;
        }
        if (magnitud.alMenos(4.0)) {
            return NARANJA;
        }
        return VERDE;
    }

    public static ClaseSismo desdeEtiqueta(String etiqueta) {
        for (ClaseSismo clase : values()) {
            if (clase.etiqueta.equalsIgnoreCase(etiqueta)) {
                return clase;
            }
        }
        throw new IllegalArgumentException("La clase debe ser rojo, naranja o verde");
    }

    public String etiqueta() {
        return etiqueta;
    }
}
