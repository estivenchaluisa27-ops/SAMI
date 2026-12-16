package com.sami.sismos.domain.model;

import java.util.List;

/**
 * Poligono geografico simple (un anillo exterior y huecos opcionales).
 *
 * <p>Cada coordenada es {@code [longitud, latitud]}, igual que en GeoJSON.
 * La pertenencia de un punto se decide con el algoritmo de ray casting, en
 * Java puro: sin Spring, JPA ni librerias geoespaciales.</p>
 */
public final class Poligono {

    private final double[][] exterior;
    private final List<double[][]> huecos;

    public Poligono(double[][] exterior) {
        this(exterior, List.of());
    }

    public Poligono(double[][] exterior, List<double[][]> huecos) {
        if (exterior == null || exterior.length < 3) {
            throw new IllegalArgumentException("El poligono necesita al menos tres vertices");
        }
        this.exterior = copiar(exterior);
        this.huecos = huecos == null ? List.of() : huecos.stream().map(Poligono::copiar).toList();
    }

    /** Indica si la coordenada cae dentro del poligono (sin contar los huecos). */
    public boolean contiene(double latitud, double longitud) {
        if (!enAnillo(exterior, latitud, longitud)) {
            return false;
        }
        for (double[][] hueco : huecos) {
            if (enAnillo(hueco, latitud, longitud)) {
                return false;
            }
        }
        return true;
    }

    private static boolean enAnillo(double[][] anillo, double latitud, double longitud) {
        boolean dentro = false;
        for (int i = 0, j = anillo.length - 1; i < anillo.length; j = i++) {
            double xi = anillo[i][0];
            double yi = anillo[i][1];
            double xj = anillo[j][0];
            double yj = anillo[j][1];
            boolean cruza = ((yi > latitud) != (yj > latitud))
                    && (longitud < (xj - xi) * (latitud - yi) / (yj - yi) + xi);
            if (cruza) {
                dentro = !dentro;
            }
        }
        return dentro;
    }

    private static double[][] copiar(double[][] anillo) {
        double[][] copia = new double[anillo.length][];
        for (int i = 0; i < anillo.length; i++) {
            copia[i] = anillo[i].clone();
        }
        return copia;
    }
}
