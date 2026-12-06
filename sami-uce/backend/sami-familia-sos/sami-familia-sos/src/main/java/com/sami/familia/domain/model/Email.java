package com.sami.familia.domain.model;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Objeto de valor: email de contacto de un miembro o del propietario.
 *
 * <p>Normaliza a minusculas y sin espacios, y protege el formato y la longitud
 * que admite la base de datos. Ninguna capa externa puede crear un email
 * invalido.</p>
 */
public record Email(String valor) {

    private static final Pattern FORMATO =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int LONGITUD_MAXIMA = 200;

    public Email {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El email es obligatorio");
        }
        valor = valor.trim().toLowerCase(Locale.ROOT);
        if (valor.length() > LONGITUD_MAXIMA) {
            throw new IllegalArgumentException(
                    "El email no puede superar " + LONGITUD_MAXIMA + " caracteres");
        }
        if (!FORMATO.matcher(valor).matches()) {
            throw new IllegalArgumentException("El email no es valido");
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}
