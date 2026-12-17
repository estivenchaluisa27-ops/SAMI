package com.sami.orion.domain.model;

import java.util.Locale;

/** Rol de un turno del chat. */
public enum RolMensaje {

    USUARIO("usuario"),
    ASISTENTE("asistente");

    private final String etiqueta;

    RolMensaje(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public static RolMensaje desde(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El rol del mensaje es obligatorio");
        }
        String limpio = valor.trim().toLowerCase(Locale.ROOT);
        if (limpio.equals("usuario") || limpio.equals("user")) {
            return USUARIO;
        }
        if (limpio.equals("asistente") || limpio.equals("assistant")) {
            return ASISTENTE;
        }
        throw new IllegalArgumentException("El rol debe ser usuario o asistente");
    }
}
