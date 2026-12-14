package com.sami.familia.domain.model;

/**
 * Objeto de valor: nombre visible de la familia. Se recorta y se protege la
 * longitud para que la base de datos no reciba texto invalido.
 */
public record NombreFamilia(String valor) {

    public static final int LONGITUD_MINIMA = 2;
    public static final int LONGITUD_MAXIMA = 100;

    public NombreFamilia {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El nombre de la familia es obligatorio");
        }
        valor = valor.trim();
        if (valor.length() < LONGITUD_MINIMA || valor.length() > LONGITUD_MAXIMA) {
            throw new IllegalArgumentException(
                    "El nombre de la familia debe tener entre " + LONGITUD_MINIMA
                            + " y " + LONGITUD_MAXIMA + " caracteres");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
