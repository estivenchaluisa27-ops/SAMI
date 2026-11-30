package com.sami.usuarios.domain.model;

/**
 * Objeto de valor: hash de la contrasena.
 *
 * <p>El agregado nunca guarda la contrasena en claro. La verificacion se
 * delega al puerto PasswordHasherPort para que el dominio no conozca BCrypt.</p>
 */
public record PasswordHash(String valor) {

    private static final int LONGITUD_MAXIMA = 100;

    public PasswordHash {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El hash de la contrasena es obligatorio");
        }
        if (valor.length() > LONGITUD_MAXIMA) {
            throw new IllegalArgumentException(
                    "El hash de la contrasena no puede superar " + LONGITUD_MAXIMA + " caracteres");
        }
    }

    @Override
    public String toString() {
        return "PasswordHash[oculto]";
    }
}
