package com.sami.alertas.domain.event;

import com.sami.alertas.domain.model.AlertaId;

import java.time.Instant;

/**
 * Evento: la alerta se envio correctamente a los suscriptores.
 */
public record AlertaEnviada(
        AlertaId alertaId,
        String sismoReferencia,
        Instant ocurridoEn
) implements EventoDominio {
}
