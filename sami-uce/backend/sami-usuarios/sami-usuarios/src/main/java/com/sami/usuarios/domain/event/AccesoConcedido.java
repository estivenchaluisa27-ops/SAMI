package com.sami.usuarios.domain.event;

import com.sami.usuarios.domain.model.Email;

import java.time.Instant;

/**
 * Evento: un usuario presento credenciales validas y obtuvo acceso.
 */
public record AccesoConcedido(
        Email email,
        Instant ocurridoEn
) implements EventoDominio {
}
