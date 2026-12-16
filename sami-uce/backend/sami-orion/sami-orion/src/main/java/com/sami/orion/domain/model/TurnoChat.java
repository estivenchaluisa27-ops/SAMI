package com.sami.orion.domain.model;

import java.util.Objects;

/**
 * Un turno de conversacion enviado por el navegador.
 * El servidor no guarda turnos: solo los usa como contexto de esta peticion.
 */
public record TurnoChat(RolMensaje rol, String contenido) {

    public static final int MAX_CARACTERES = 500;

    public TurnoChat {
        Objects.requireNonNull(rol, "El rol del mensaje es obligatorio");
        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException("El contenido del mensaje es obligatorio");
        }
        contenido = contenido.trim();
        if (contenido.length() > MAX_CARACTERES) {
            throw new IllegalArgumentException(
                    "El contenido del mensaje no puede superar " + MAX_CARACTERES + " caracteres");
        }
    }

    public static TurnoChat usuario(String contenido) {
        return new TurnoChat(RolMensaje.USUARIO, contenido);
    }

    public static TurnoChat asistente(String contenido) {
        return new TurnoChat(RolMensaje.ASISTENTE, contenido);
    }
}
