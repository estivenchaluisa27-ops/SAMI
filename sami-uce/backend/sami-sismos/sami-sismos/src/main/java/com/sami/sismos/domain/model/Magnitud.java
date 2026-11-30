package com.sami.sismos.domain.model;

/**
 * Objeto de valor: magnitud sismica. El rango fisico plausible se protege en
 * el constructor; ninguna capa externa puede crear una magnitud invalida.
 */
public record Magnitud(double valor) {

    public static final double MINIMA = -3.0;
    public static final double MAXIMA = 10.0;

    public Magnitud {
        if (!Double.isFinite(valor) || valor < MINIMA || valor > MAXIMA) {
            throw new IllegalArgumentException(
                    "La magnitud debe estar entre " + MINIMA + " y " + MAXIMA);
        }
    }

    public boolean alMenos(double minimo) {
        return valor >= minimo;
    }

    @Override
    public String toString() {
        return Double.toString(valor);
    }
}
