package com.sami.sismos.domain.model;

/**
 * Objeto de valor: profundidad del hipocentro en kilometros. Se aceptan
 * valores ligeramente negativos (sismos sobre el nivel del mar) y hasta
 * 800 km, el limite fisico observado en zonas de subduccion.
 */
public record Profundidad(double kilometros) {

    public static final double MINIMA = -10.0;
    public static final double MAXIMA = 800.0;

    public Profundidad {
        if (!Double.isFinite(kilometros) || kilometros < MINIMA || kilometros > MAXIMA) {
            throw new IllegalArgumentException(
                    "La profundidad debe estar entre " + MINIMA + " y " + MAXIMA + " km");
        }
    }
}
