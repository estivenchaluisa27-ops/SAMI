package com.sami.usuarios.domain.model;

/**
 * Objeto de valor: nombre visible del usuario.
 *
 * <p>Recorta espacios y exige entre 2 y 100 caracteres, el mismo limite que
 * declara el formulario de registro.</p>
 */
public record NombreUsuario(String valor) {

    public static final int LONGITUD_MINIMA = 2;
    public static final int LONGITUD_MAXIMA = 100;

    public NombreUsuario {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        valor = valor.trim();
        if (valor.length() < LONGITUD_MINIMA || valor.length() > LONGITUD_MAXIMA) {
            throw new IllegalArgumentException(
                    "El nombre debe tener entre " + LONGITUD_MINIMA
                            + " y " + LONGITUD_MAXIMA + " caracteres");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
