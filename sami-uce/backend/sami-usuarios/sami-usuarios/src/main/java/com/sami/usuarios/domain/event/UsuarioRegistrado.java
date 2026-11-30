package com.sami.usuarios.domain.event;

import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.model.Rol;

import java.time.Instant;

/**
 * Evento: se creo una cuenta nueva en el contexto Identidad y Accesos.
 */
public record UsuarioRegistrado(
        Email email,
        Rol rol,
        Instant ocurridoEn
) implements EventoDominio {
}
